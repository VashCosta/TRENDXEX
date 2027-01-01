/**
 * TRENDVEX — Google Apps Script MailApp Email Relay
 *
 * Security & privacy design:
 * - Store the shared secret in Script Properties under key: TRENDVEX_RELAY_SECRET
 * - Never hardcode secrets in this file.
 * - Never log OTP codes, email bodies, passwords, or the relay secret.
 * - Returns RELAY_ACCEPTED (never claims inbox DELIVERED).
 * - Checks MailApp.getRemainingDailyQuota() before sending.
 * - Deduplicates repeated requests using CacheService when idempotencyKey is provided.
 *
 * Deployment:
 * - Deploy -> New deployment -> Web app
 * - Execute as: Me (script owner)
 * - Who has access: Anyone (if permitted by your Google account policy)
 * - Copy the /exec URL into backend env GOOGLE_APPS_SCRIPT_MAIL_URL
 */

var SECRET_PROPERTY_KEY = 'TRENDVEX_RELAY_SECRET';
var SENDER_DISPLAY_NAME = 'TRENDVEX';
var DEDUPE_TTL_SECONDS = 21600; // 6 hours (CacheService max)
var MAX_SUBJECT_LENGTH = 200;
var MAX_BODY_LENGTH = 100000;

/**
 * Safe health check endpoint (GET <url>?action=health).
 * Does NOT reveal the relay secret, Script Properties, or owner email address.
 */
function doGet(e) {
  try {
    var action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action).toLowerCase() : 'health';
    if (action !== 'health') {
      return jsonResponse({ ok: false, code: 'BAD_REQUEST', error: 'Unsupported action.' });
    }
    var configured = Boolean(getConfiguredSecret());
    var remainingQuota = safeRemainingQuota();
    return jsonResponse({
      ok: true,
      service: 'TRENDVEX MailApp Relay',
      status: !configured ? 'RELAY_NOT_CONFIGURED' : (remainingQuota !== null && remainingQuota <= 0 ? 'QUOTA_EXCEEDED' : 'READY'),
      configured: configured,
      remainingDailyQuota: remainingQuota
    });
  } catch (err) {
    return jsonResponse({
      ok: false,
      code: 'HEALTH_ERROR',
      error: 'Unable to complete health check.'
    });
  }
}

/**
 * Main relay endpoint called exclusively by the TRENDVEX Spring Boot backend.
 * Expected JSON payload:
 * {
 *   "secret": "...",
 *   "to": "recipient@example.com",
 *   "subject": "...",
 *   "textBody": "...",
 *   "htmlBody": "...",
 *   "replyTo": "optional@example.com",
 *   "idempotencyKey": "optional-unique-key"
 * }
 *
 * Optional safe health check via POST: { "action": "health" }
 */
function doPost(e) {
  try {
    if (!e || !e.postData || !e.postData.contents) {
      return jsonResponse({ ok: false, code: 'INVALID_JSON', error: 'Request body is required.' });
    }

    var payload;
    try {
      payload = JSON.parse(e.postData.contents);
    } catch (parseErr) {
      return jsonResponse({ ok: false, code: 'INVALID_JSON', error: 'Request body must be valid JSON.' });
    }

    if (!payload || typeof payload !== 'object') {
      return jsonResponse({ ok: false, code: 'INVALID_JSON', error: 'JSON object expected.' });
    }

    // Optional POST health check (reveals no secret or private config)
    if (String(payload.action || '').toLowerCase() === 'health') {
      var isReady = Boolean(getConfiguredSecret());
      var q = safeRemainingQuota();
      return jsonResponse({
        ok: true,
        service: 'TRENDVEX MailApp Relay',
        status: !isReady ? 'RELAY_NOT_CONFIGURED' : (q !== null && q <= 0 ? 'QUOTA_EXCEEDED' : 'READY'),
        configured: isReady,
        remainingDailyQuota: q
      });
    }

    // 1. Validate configured Script Property secret
    var expectedSecret = getConfiguredSecret();
    if (!expectedSecret) {
      return jsonResponse({
        ok: false,
        code: 'RELAY_NOT_CONFIGURED',
        error: 'TRENDVEX_RELAY_SECRET is not set in Script Properties.'
      });
    }

    // 2. Constant-time secret verification (never log either secret)
    var providedSecret = typeof payload.secret === 'string' ? payload.secret : '';
    if (!constantTimeEquals(providedSecret, expectedSecret)) {
      return jsonResponse({
        ok: false,
        code: 'UNAUTHORIZED',
        error: 'Unauthorized relay request.'
      });
    }

    // 3. Validate recipient email
    var to = cleanSingleLine(payload.to).toLowerCase();
    if (!isValidEmail(to)) {
      return jsonResponse({
        ok: false,
        code: 'INVALID_RECIPIENT',
        error: 'A valid recipient email address is required.'
      });
    }

    // 4. Validate subject (strip CR/LF to prevent header injection)
    var subject = cleanSingleLine(payload.subject);
    if (!subject) {
      return jsonResponse({
        ok: false,
        code: 'INVALID_SUBJECT',
        error: 'Email subject is required.'
      });
    }
    if (subject.length > MAX_SUBJECT_LENGTH) {
      subject = subject.substring(0, MAX_SUBJECT_LENGTH);
    }

    // 5. Validate body content
    var textBody = typeof payload.textBody === 'string' ? payload.textBody : '';
    var htmlBody = typeof payload.htmlBody === 'string' ? payload.htmlBody : '';
    if (!textBody && !htmlBody) {
      return jsonResponse({
        ok: false,
        code: 'INVALID_BODY',
        error: 'At least textBody or htmlBody is required.'
      });
    }
    if (textBody.length > MAX_BODY_LENGTH || htmlBody.length > MAX_BODY_LENGTH) {
      return jsonResponse({
        ok: false,
        code: 'BODY_TOO_LARGE',
        error: 'Email body exceeds maximum supported size.'
      });
    }

    // 6. Optional Reply-To validation
    var replyTo = cleanSingleLine(payload.replyTo).toLowerCase();
    if (replyTo && !isValidEmail(replyTo)) {
      return jsonResponse({
        ok: false,
        code: 'INVALID_REPLY_TO',
        error: 'Provided replyTo address is invalid.'
      });
    }

    // 7. Duplicate-send protection via CacheService (if idempotencyKey provided)
    var idemKey = cleanSingleLine(payload.idempotencyKey);
    var cache = null;
    var cacheKey = '';
    if (idemKey) {
      cache = CacheService.getScriptCache();
      cacheKey = 'tvx_idem_' + sha256Hex(idemKey).substring(0, 48);
      var existingMsgId = cache.get(cacheKey);
      if (existingMsgId) {
        return jsonResponse({
          ok: true,
          status: 'RELAY_ACCEPTED',
          duplicate: true,
          messageId: existingMsgId,
          remainingDailyQuota: safeRemainingQuota()
        });
      }
    }

    // 8. Check remaining daily MailApp quota before sending
    var quotaBefore = safeRemainingQuota();
    if (quotaBefore !== null && quotaBefore <= 0) {
      return jsonResponse({
        ok: false,
        code: 'QUOTA_EXCEEDED',
        error: 'MailApp daily sending quota is exhausted.',
        remainingDailyQuota: quotaBefore
      });
    }

    // 9. Send email via MailApp (executes as authorized script owner)
    var options = {
      to: to,
      subject: subject,
      name: SENDER_DISPLAY_NAME,
      body: textBody || stripHtml(htmlBody)
    };
    if (htmlBody) {
      options.htmlBody = htmlBody;
    }
    if (replyTo) {
      options.replyTo = replyTo;
    }

    MailApp.sendEmail(options);

    var messageId = 'gas-' + Utilities.getUuid();
    if (cache && cacheKey) {
      cache.put(cacheKey, messageId, DEDUPE_TTL_SECONDS);
    }

    var quotaAfter = safeRemainingQuota();
    // Safe operational response: RELAY_ACCEPTED (never claims inbox DELIVERED)
    return jsonResponse({
      ok: true,
      status: 'RELAY_ACCEPTED',
      duplicate: false,
      messageId: messageId,
      remainingDailyQuota: quotaAfter
    });
  } catch (err) {
    var rawMessage = (err && err.message) ? String(err.message) : 'MailApp send failed.';
    var lower = rawMessage.toLowerCase();
    var code = 'MAILAPP_ERROR';
    if (lower.indexOf('quota') >= 0 || lower.indexOf('too many times') >= 0 || lower.indexOf('limit exceeded') >= 0) {
      code = 'QUOTA_EXCEEDED';
    } else if (lower.indexOf('invalid email') >= 0 || lower.indexOf('invalid argument') >= 0) {
      code = 'INVALID_RECIPIENT';
    }
    // Safe error response (do not dump stack traces or request payload)
    return jsonResponse({
      ok: false,
      code: code,
      error: rawMessage.substring(0, 200),
      remainingDailyQuota: safeRemainingQuota()
    });
  }
}

/**
 * Run this once manually from the Apps Script editor to trigger the
 * Google MailApp authorization consent prompt without sending an email.
 */
function authorizeMailApp() {
  var quota = MailApp.getRemainingDailyQuota();
  Logger.log('MailApp authorized. Remaining daily quota: ' + quota);
}

function getConfiguredSecret() {
  var props = PropertiesService.getScriptProperties();
  var val = props.getProperty(SECRET_PROPERTY_KEY);
  return (val && String(val).trim().length > 0) ? String(val).trim() : '';
}

function safeRemainingQuota() {
  try {
    return MailApp.getRemainingDailyQuota();
  } catch (e) {
    return null;
  }
}

function constantTimeEquals(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string') {
    return false;
  }
  var len = Math.max(a.length, b.length);
  var diff = a.length ^ b.length;
  for (var i = 0; i < len; i++) {
    var ca = i < a.length ? a.charCodeAt(i) : 0;
    var cb = i < b.length ? b.charCodeAt(i) : 0;
    diff |= (ca ^ cb);
  }
  return diff === 0 && a.length > 0;
}

function isValidEmail(email) {
  if (!email || email.length > 254) return false;
  return /^[^\s@<>]+@[^\s@<>]+\.[^\s@<>]+$/.test(email);
}

function cleanSingleLine(val) {
  if (val === null || val === undefined) return '';
  return String(val).replace(/[\r\n]+/g, ' ').trim();
}

function stripHtml(html) {
  return String(html || '').replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim();
}

function sha256Hex(input) {
  var raw = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, input, Utilities.Charset.UTF_8);
  var out = '';
  for (var i = 0; i < raw.length; i++) {
    var byteVal = raw[i] < 0 ? raw[i] + 256 : raw[i];
    out += (byteVal < 16 ? '0' : '') + byteVal.toString(16);
  }
  return out;
}

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

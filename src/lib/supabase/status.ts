export interface SystemStatus {
  supabaseConfigured: boolean;
  openAiConfigured: boolean;
  geminiConfigured: boolean;
  aiConfigured: boolean;
  primaryAiProvider: 'openai' | 'gemini';
  metaConfigured: boolean;
  cronSecretConfigured: boolean;
}

export function getSystemStatus(): SystemStatus {
  const supabaseUrl = process.env.NEXT_PUBLIC_SUPABASE_URL;
  const supabaseAnonKey = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY;
  const openAiKey = process.env.OPENAI_API_KEY;
  const geminiKey = process.env.GEMINI_API_KEY;
  const metaAppId = process.env.META_APP_ID;
  const metaAppSecret = process.env.META_APP_SECRET;
  const cronSecret = process.env.CRON_SECRET;

  const supabaseConfigured = Boolean(
    supabaseUrl &&
    supabaseAnonKey &&
    !supabaseUrl.includes('placeholder') &&
    !supabaseAnonKey.includes('placeholder')
  );

  const openAiConfigured = Boolean(
    openAiKey &&
    openAiKey.length > 10 &&
    !openAiKey.includes('placeholder') &&
    !openAiKey.includes('your-')
  );

  const geminiConfigured = Boolean(
    geminiKey &&
    geminiKey.length > 10 &&
    !geminiKey.includes('placeholder') &&
    !geminiKey.includes('your-')
  );

  const metaConfigured = Boolean(
    metaAppId &&
    metaAppSecret &&
    !metaAppId.includes('placeholder') &&
    !metaAppSecret.includes('placeholder')
  );

  const cronSecretConfigured = Boolean(
    cronSecret &&
    !cronSecret.includes('placeholder')
  );

  const primaryAiProvider = (process.env.AI_PRIMARY_PROVIDER === 'gemini' ? 'gemini' : 'openai') as 'openai' | 'gemini';

  return {
    supabaseConfigured,
    openAiConfigured,
    geminiConfigured,
    aiConfigured: openAiConfigured || geminiConfigured,
    primaryAiProvider,
    metaConfigured,
    cronSecretConfigured,
  };
}

import re
from typing import List, Dict, Any, Tuple

# Curated sentiment lexicon for social media text and comments
POSITIVE_WORDS = {
    "great", "awesome", "amazing", "love", "excellent", "best", "fantastic", "brilliant",
    "helpful", "insightful", "valuable", "super", "clean", "smooth", "perfect", "favorite",
    "inspiring", "genius", "cool", "fire", "goat", "masterpiece", "informative", "underrated",
    "good", "nice", "enjoyed", "fascinating", "recommend", "liked", "gem", "pro", "impressive",
    "legend", "stellar", "gold", "sublime", "solid", "incredible", "beautiful", "mustwatch"
}

NEGATIVE_WORDS = {
    "terrible", "horrible", "awful", "bad", "worst", "hate", "boring", "useless", "trash",
    "waste", "clickbait", "disappointed", "disappointing", "annoying", "poor", "confusing",
    "misleading", "overrated", "scam", "wrong", "fake", "cringe", "cringey", "stupid",
    "garbage", "broken", "laggy", "fail", "failed", "unhelpful", "pointless", "flawed", "ridiculous"
}

NEGATION_WORDS = {"not", "no", "never", "hardly", "barely", "scarcely", "without", "isn't", "aren't", "wasn't", "don't", "doesn't", "can't", "won't"}

class SentimentAnalyzer:
    def analyze_text(self, text: str) -> Tuple[float, str]:
        """Returns a sentiment score between -1.0 (very negative) and +1.0 (very positive), and label."""
        if not text:
            return 0.0, "neutral"

        tokens = re.findall(r"\b[a-zA-Z']+\b", text.lower())
        if not tokens:
            return 0.0, "neutral"

        score = 0.0
        negate = False

        for i, word in enumerate(tokens):
            if word in NEGATION_WORDS:
                negate = True
                continue

            word_val = 0.0
            if word in POSITIVE_WORDS:
                word_val = 1.0
            elif word in NEGATIVE_WORDS:
                word_val = -1.0

            if word_val != 0.0:
                if negate:
                    word_val *= -0.75 # Inverse meaning
                    negate = False
                score += word_val

        # Normalize score
        normalized = max(-1.0, min(1.0, score / max(1.0, len(tokens) * 0.15)))
        
        if normalized > 0.15:
            label = "positive"
        elif normalized < -0.15:
            label = "negative"
        else:
            label = "neutral"

        return normalized, label

    def analyze_dataset(self, caption_text: str, comments: List[str]) -> Dict[str, Any]:
        """
        Analyzes creator caption and accessible public comments.
        Maintains strict transparency regarding sample size and limitations.
        """
        caption_score, caption_label = self.analyze_text(caption_text or "")

        if not comments:
            # Only caption analyzed
            pos_pct = 100.0 if caption_label == "positive" else 0.0
            neu_pct = 100.0 if caption_label == "neutral" else 0.0
            neg_pct = 100.0 if caption_label == "negative" else 0.0

            return {
                "positive": pos_pct,
                "neutral": neu_pct,
                "negative": neg_pct,
                "sample_size": 1 if caption_text else 0,
                "caption_sentiment": caption_label if caption_text else "unavailable",
                "comments_sentiment": "no_comments_accessible",
                "sampling_limitations": "Only creator caption text was analyzed. Public audience comments were not accessible via the authorized API or have been disabled.",
                "themes": ["Creator Announcement"] if caption_text else []
            }

        pos_count = 0
        neu_count = 0
        neg_count = 0
        themes: List[str] = []

        for c in comments:
            _, label = self.analyze_text(c)
            if label == "positive":
                pos_count += 1
            elif label == "negative":
                neg_count += 1
            else:
                neu_count += 1

        total = len(comments)
        pos_pct = round((pos_count / total) * 100.0, 1)
        neu_pct = round((neu_count / total) * 100.0, 1)
        neg_pct = round((neg_count / total) * 100.0, 1)

        # Detect comment sentiment label
        if pos_pct >= 55.0:
            audience_sentiment = "predominantly_positive"
        elif neg_pct >= 35.0:
            audience_sentiment = "predominantly_critical"
        elif pos_pct > neg_pct + 15:
            audience_sentiment = "favorable_leaning"
        else:
            audience_sentiment = "mixed_or_neutral"

        # Theme detection in comments
        sample_text = " ".join(comments).lower()
        if any(w in sample_text for w in ["help", "how", "question", "where", "why", "tutorial"]):
            themes.append("Inquiries & How-To Questions")
        if any(w in sample_text for w in ["love", "agree", "accurate", "spot on", "great video", "thanks"]):
            themes.append("Community Affirmation")
        if any(w in sample_text for w in ["disagree", "wrong", "missed", "actually", "debate"]):
            themes.append("Counter-Arguments & Discussion")
        if any(w in sample_text for w in ["audio", "sound", "volume", "music", "mic"]):
            themes.append("Production & Audio Feedback")

        if not themes:
            themes.append("General Audience Engagement")

        return {
            "positive": pos_pct,
            "neutral": neu_pct,
            "negative": neg_pct,
            "sample_size": total,
            "caption_sentiment": caption_label,
            "comments_sentiment": audience_sentiment,
            "sampling_limitations": f"Analysis evaluated {total} recent public comments returned by the authorized platform API endpoint. It does not represent full historical replies.",
            "themes": themes
        }

sentiment_service = SentimentAnalyzer()

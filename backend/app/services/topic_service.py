import re
from typing import List, Dict, Any
from collections import Counter

STOPWORDS = {
    "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", "any", "are",
    "aren't", "as", "at", "be", "because", "been", "before", "being", "below", "between", "both",
    "but", "by", "can't", "cannot", "could", "couldn't", "did", "didn't", "do", "does", "doesn't",
    "doing", "don't", "down", "during", "each", "few", "for", "from", "further", "had", "hadn't",
    "has", "hasn't", "have", "haven't", "having", "he", "he'd", "he'll", "he's", "her", "here",
    "here's", "hers", "herself", "him", "himself", "his", "how", "how's", "i", "i'd", "i'll",
    "i'm", "i've", "if", "in", "into", "is", "isn't", "it", "it's", "its", "itself", "let's",
    "me", "more", "most", "mustn't", "my", "myself", "no", "nor", "not", "of", "off", "on", "once",
    "only", "or", "other", "ought", "our", "ours", "ourselves", "out", "over", "own", "same",
    "shan't", "she", "she'd", "she'll", "she's", "should", "shouldn't", "so", "some", "such",
    "than", "that", "that's", "the", "their", "theirs", "them", "themselves", "then", "there",
    "there's", "these", "they", "they'd", "they'll", "they're", "they've", "this", "those",
    "through", "to", "too", "under", "until", "up", "very", "was", "wasn't", "we", "we'd",
    "we'll", "we're", "we've", "were", "weren't", "what", "what's", "when", "when's", "where",
    "where's", "which", "while", "who", "who's", "whom", "why", "why's", "with", "won't",
    "would", "wouldn't", "you", "you'd", "you'll", "you're", "you've", "your", "yours",
    "yourself", "yourselves", "https", "http", "com", "www", "via", "amp"
}

CTA_PATTERNS = [
    (r"\b(link in bio|check bio)\b", "Profile Link (Bio CTA)"),
    (r"\b(comment below|drop a comment|leave a comment|tell me in the comments)\b", "Comment Prompt (Engagement CTA)"),
    (r"\b(subscribe|sub to the channel|hit subscribe)\b", "Channel Subscription CTA"),
    (r"\b(save this|save for later|bookmark)\b", "Save / Bookmark CTA"),
    (r"\b(share this|share with|tag a friend|repost)\b", "Share / Amplification CTA"),
    (r"\b(follow for more|follow us|join the community)\b", "Follower Growth CTA"),
    (r"\b(sign up|register now|download|click below)\b", "Direct Conversion CTA")
]

class TopicService:
    def extract_hashtags(self, text: str) -> List[Dict[str, Any]]:
        if not text:
            return []
        tags = re.findall(r"#(\w+)", text)
        counter = Counter([t.lower() for t in tags])
        return [{"tag": f"#{tag}", "count": count} for tag, count in counter.most_common(12)]

    def extract_keywords(self, text: str, extra_tags: List[str] = None) -> List[Dict[str, Any]]:
        if not text:
            return []
        words = re.findall(r"\b[a-zA-Z]{3,20}\b", text.lower())
        meaningful = [w for w in words if w not in STOPWORDS]
        
        # Include tags if available
        if extra_tags:
            for t in extra_tags:
                clean_t = re.sub(r'[^a-zA-Z]', '', t).lower()
                if clean_t and len(clean_t) >= 3 and clean_t not in STOPWORDS:
                    meaningful.append(clean_t)

        counter = Counter(meaningful)
        return [{"word": word, "count": count} for word, count in counter.most_common(10)]

    def extract_topics(self, text: str, keywords: List[Dict[str, Any]]) -> List[str]:
        text_lower = text.lower() if text else ""
        keyword_set = {k["word"] for k in keywords}
        topics = []

        domain_maps = {
            "Artificial Intelligence & Machine Learning": ["ai", "gpt", "model", "llm", "neural", "prompt", "robot", "algorithm"],
            "Software Engineering & Dev": ["code", "developer", "programming", "python", "javascript", "react", "nextjs", "backend", "frontend", "api"],
            "Business & Creator Economy": ["growth", "monetization", "business", "creator", "strategy", "revenue", "founder", "sales", "brand"],
            "Fitness, Health & Wellness": ["workout", "fitness", "gym", "diet", "nutrition", "health", "exercise", "lifting", "training"],
            "Tech Hardware & Consumer Electronics": ["iphone", "apple", "samsung", "camera", "battery", "laptop", "screen", "gadget", "processor"],
            "Entertainment & Pop Culture": ["movie", "trailer", "game", "gaming", "music", "episode", "season", "review"]
        }

        for topic_name, triggers in domain_maps.items():
            if any(t in text_lower or t in keyword_set for t in triggers):
                topics.append(topic_name)

        if not topics:
            topics.append("General Content & Discussion")

        return topics[:4]

    def evaluate_readability(self, text: str) -> Dict[str, Any]:
        if not text:
            return {"reading_ease_score": 0, "reading_level": "Empty text", "avg_sentence_length": 0, "word_count": 0}

        sentences = [s.strip() for s in re.split(r'[.!?]+', text) if s.strip()]
        words = re.findall(r"\b[a-zA-Z0-9']+\b", text)

        word_count = len(words)
        sentence_count = max(1, len(sentences))
        avg_sentence_len = round(word_count / sentence_count, 1)

        # Estimate syllables
        syllables = sum(max(1, len(re.findall(r'[aeiouy]+', w.lower()))) for w in words)
        avg_syllables_per_word = syllables / max(1, word_count)

        # Flesch Reading Ease Formula approximation
        # 206.835 - 1.015 * (total words / total sentences) - 84.6 * (total syllables / total words)
        flesch_score = round(206.835 - (1.015 * avg_sentence_len) - (84.6 * avg_syllables_per_word), 1)
        flesch_score = max(0.0, min(100.0, flesch_score))

        if flesch_score >= 80:
            level = "Very Easy (Casual / Conversational)"
        elif flesch_score >= 60:
            level = "Standard (Easily Scannable Social Copy)"
        elif flesch_score >= 40:
            level = "Moderately Complex (In-depth breakdown)"
        else:
            level = "Dense / Academic"

        return {
            "reading_ease_score": flesch_score,
            "reading_level": level,
            "avg_sentence_length": avg_sentence_len,
            "word_count": word_count
        }

    def evaluate_hook(self, text: str) -> Dict[str, Any]:
        if not text:
            return {"clarity_rating": "No caption provided", "has_question": False, "opening_length_chars": 0, "hook_text": ""}

        lines = [line.strip() for line in text.splitlines() if line.strip()]
        first_line = lines[0] if lines else text[:120]
        has_question = "?" in first_line
        char_count = len(first_line)

        # Hook quality heuristic
        if char_count <= 140 and (has_question or any(w in first_line.lower() for w in ["why", "how", "the secret", "stop", "never", "watch", "best", "3 things"])):
            rating = "Strong Hook (Compelling, punchy opening)"
        elif char_count <= 200:
            rating = "Moderate Hook (Clear context, but lacks urgency)"
        else:
            rating = "Lengthy Opening (Risk of truncation before 'more' fold)"

        return {
            "clarity_rating": rating,
            "has_question": has_question,
            "opening_length_chars": char_count,
            "hook_text": first_line[:120] + ("..." if len(first_line) > 120 else "")
        }

    def evaluate_cta(self, text: str) -> Dict[str, Any]:
        if not text:
            return {"has_cta": False, "detected_types": [], "summary": "No call to action present."}

        detected = []
        for pattern, label in CTA_PATTERNS:
            if re.search(pattern, text, re.IGNORECASE):
                detected.append(label)

        return {
            "has_cta": len(detected) > 0,
            "detected_types": detected,
            "summary": f"Detected {len(detected)} active call-to-action directive(s)." if detected else "No explicit call-to-action detected in accessible text."
        }

    def analyze_content(self, text: str, extra_tags: List[str] = None) -> Dict[str, Any]:
        keywords = self.extract_keywords(text, extra_tags)
        hashtags = self.extract_hashtags(text)
        topics = self.extract_topics(text, keywords)
        readability = self.evaluate_readability(text)
        hook = self.evaluate_hook(text)
        cta = self.evaluate_cta(text)

        return {
            "keywords": keywords,
            "hashtags": hashtags,
            "topics": topics,
            "caption_readability": readability,
            "hook_clarity": hook,
            "cta_presence": cta,
            "themes": topics
        }

topic_service = TopicService()

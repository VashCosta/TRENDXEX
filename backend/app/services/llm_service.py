import json
import httpx
from typing import Dict, Any, List, Optional
from app.config import settings

class LLMService:
    @property
    def openai_key(self) -> Optional[str]:
        return settings.OPENAI_API_KEY

    @property
    def gemini_key(self) -> Optional[str]:
        return settings.GEMINI_API_KEY

    @property
    def provider(self) -> str:
        return settings.AI_PROVIDER

    def is_configured(self) -> bool:
        return bool(
            (self.openai_key and len(self.openai_key) > 10) or
            (self.gemini_key and len(self.gemini_key) > 10)
        )

    def _normalize_recommendations(self, raw_list: Any) -> Optional[List[Dict[str, Any]]]:
        if not isinstance(raw_list, list):
            return None
        normalized = []
        for item in raw_list:
            if not isinstance(item, dict):
                continue
            action = str(item.get("action", "")).strip()
            evidence = str(item.get("evidence", "")).strip()
            goal = str(item.get("goal", "")).strip()
            confidence = str(item.get("confidence", "high")).strip().lower()
            if confidence not in ("high", "medium", "low"):
                confidence = "medium"
            limitations = str(item.get("limitations") or item.get("limitation") or "Subject to audience demographic variation.").strip()
            
            if action and evidence:
                normalized.append({
                    "action": action,
                    "evidence": evidence,
                    "goal": goal or "Optimize engagement and content distribution.",
                    "confidence": confidence,
                    "limitations": limitations
                })
        return normalized[:4] if len(normalized) >= 2 else None

    async def _call_openai(self, prompt: str) -> Optional[List[Dict[str, Any]]]:
        if not self.openai_key or len(self.openai_key) <= 10:
            return None
        try:
            async with httpx.AsyncClient(timeout=14.0) as client:
                res = await client.post(
                    "https://api.openai.com/v1/chat/completions",
                    headers={
                        "Authorization": f"Bearer {self.openai_key}",
                        "Content-Type": "application/json"
                    },
                    json={
                        "model": "gpt-4o-mini",
                        "messages": [
                            {"role": "system", "content": "You are a professional social media intelligence analyst. Always respond in strict valid JSON array format."},
                            {"role": "user", "content": prompt}
                        ],
                        "temperature": 0.4,
                        "max_tokens": 1200
                    }
                )
                if res.status_code == 200:
                    content = res.json()["choices"][0]["message"]["content"].strip()
                    if content.startswith("```"):
                        content = content.strip("`").lstrip("json").strip()
                    parsed = json.loads(content)
                    return self._normalize_recommendations(parsed)
        except Exception:
            pass
        return None

    async def _call_gemini(self, prompt: str) -> Optional[List[Dict[str, Any]]]:
        if not self.gemini_key or len(self.gemini_key) <= 10:
            return None
        try:
            async with httpx.AsyncClient(timeout=14.0) as client:
                gemini_url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key={self.gemini_key}"
                res = await client.post(
                    gemini_url,
                    headers={"Content-Type": "application/json"},
                    json={
                        "contents": [{"parts": [{"text": prompt}]}],
                        "generationConfig": {
                            "temperature": 0.4,
                            "maxOutputTokens": 2048,
                            "responseMimeType": "application/json"
                        }
                    }
                )
                if res.status_code == 200:
                    data = res.json()
                    candidates = data.get("candidates", [])
                    if candidates:
                        text = candidates[0].get("content", {}).get("parts", [{}])[0].get("text", "").strip()
                        if text.startswith("```"):
                            text = text.strip("`").lstrip("json").strip()
                        parsed = json.loads(text)
                        return self._normalize_recommendations(parsed)
        except Exception:
            pass
        return None

    async def generate_enhanced_insights(
        self,
        platform: str,
        content_type: str,
        title: str,
        caption: str,
        metrics: Dict[str, Any],
        sentiment_data: Dict[str, Any],
        comments_sample: List[str]
    ) -> Optional[List[Dict[str, Any]]]:
        """
        Calls configured LLM (OpenAI or Gemini) to generate grounded recommendations.
        Falls back cleanly across providers or to rule-based engine if LLM fails.
        """
        if not self.is_configured():
            return None

        prompt = (
            f"You are a senior social media intelligence analyst for TRENDVEX.\n"
            f"Analyze this {platform.upper()} {content_type}:\n"
            f"- Title: {title}\n"
            f"- Caption/Description: {caption[:500]}\n"
            f"- Verified Metrics: Views: {metrics.get('views')}, Likes: {metrics.get('likes')}, Comments: {metrics.get('comments')}, Shares: {metrics.get('shares')}, Engagement Rate: {metrics.get('engagement_rate')}%\n"
            f"- Audience Sentiment: {sentiment_data.get('positive')}% Positive, {sentiment_data.get('negative')}% Critical ({sentiment_data.get('sample_size')} comments analyzed)\n"
            f"- Comments Sample: {json.dumps(comments_sample[:10])}\n\n"
            f"Generate exactly 3 actionable, evidence-based recommendations grounded strictly in this data.\n"
            f"Return ONLY a valid JSON array of objects with keys: action, evidence, goal, confidence (high/medium/low), limitations."
        )

        # Primary order based on configured provider
        if self.provider == "gemini":
            result = await self._call_gemini(prompt)
            if result:
                return result
            return await self._call_openai(prompt)
        else:
            # Default / openai primary
            result = await self._call_openai(prompt)
            if result:
                return result
            return await self._call_gemini(prompt)

llm_service = LLMService()

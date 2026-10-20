from typing import List, Dict, Any

class RecommendationEngine:
    def generate_recommendations(
        self,
        platform: str,
        content_type: str,
        metrics: Dict[str, Any],
        sentiment_data: Dict[str, Any],
        content_intel: Dict[str, Any]
    ) -> List[Dict[str, Any]]:
        recs: List[Dict[str, Any]] = []

        views = metrics.get("views")
        likes = metrics.get("likes")
        comments_count = metrics.get("comments")
        shares = metrics.get("shares")
        engagement_rate = metrics.get("engagement_rate")

        hook_clarity = content_intel.get("hook_clarity", {})
        readability = content_intel.get("caption_readability", {})
        cta_info = content_intel.get("cta_presence", {})
        hashtags = content_intel.get("hashtags", [])

        # Recommendation 1: Call-to-action directive
        if not cta_info.get("has_cta"):
            recs.append({
                "action": "Integrate a single, clear conversational prompt in your caption or pinned comment.",
                "evidence": "Zero explicit calls-to-action were detected in the caption text.",
                "goal": "Spark qualified audience comments and stimulate algorithmic engagement cues.",
                "confidence": "high",
                "limitations": "Engagement increases rely on viewers finding the prompt relevant to the video topic."
            })
        else:
            detected_types = ", ".join(cta_info.get("detected_types", []))
            recs.append({
                "action": f"Refine the existing call-to-action ({detected_types}) to be more specific to audience inquiries.",
                "evidence": f"A CTA was detected ({detected_types}).",
                "goal": "Improve comment depth beyond one-word responses by posing open-ended debate questions.",
                "confidence": "medium",
                "limitations": "Viewer comment willingness depends heavily on creator-viewer trust."
            })

        # Recommendation 2: Hook Optimization
        if hook_clarity.get("opening_length_chars", 0) > 140:
            recs.append({
                "action": "Shorten the opening hook line to under 120 characters before the platform line break fold.",
                "evidence": f"Opening line length is {hook_clarity.get('opening_length_chars')} characters, which may be truncated on mobile feeds.",
                "goal": "Prevent viewer scroll-past and immediately communicate the core value proposition.",
                "confidence": "high",
                "limitations": "Short hooks improve first-second retention but cannot compensate for weak content payoff."
            })
        elif not hook_clarity.get("has_question"):
            recs.append({
                "action": "Experiment with leading with an intriguing question or tension-building statement.",
                "evidence": "The opening hook does not utilize a question mark or mystery gap.",
                "goal": "Stimulate cognitive curiosity to increase initial watch time or caption reading rate.",
                "confidence": "medium",
                "limitations": "Excessive sensationalism risks high churn if not genuinely answered."
            })

        # Recommendation 3: Hashtag and Tag Density
        tag_count = len(hashtags)
        if tag_count == 0:
            recs.append({
                "action": f"Incorporate 3 to 5 specific descriptive tags relevant to your exact niche.",
                "evidence": "No hashtags were detected in the caption or description.",
                "goal": "Assist search indexing and categorical classification on {platform.capitalize()}.",
                "confidence": "medium",
                "limitations": "Tags help platform categorizers but do not guarantee feed placement or reach."
            })
        elif tag_count > 10:
            recs.append({
                "action": "Reduce hashtag count to 3-5 hyper-targeted niche tags rather than broad generic terms.",
                "evidence": f"{tag_count} hashtags detected. High tag density can dilute thematic topical indexing.",
                "goal": "Clarify categorical relevance signals for the platform recommendation algorithm.",
                "confidence": "high",
                "limitations": "Algorithm weight given to tags varies by platform and updates frequently."
            })

        # Recommendation 4: Audience Comment Sentiment Reaction
        audience_sentiment = sentiment_data.get("comments_sentiment")
        sample_size = sentiment_data.get("sample_size", 0)
        
        if sample_size > 0 and audience_sentiment == "predominantly_critical":
            recs.append({
                "action": "Address recurring feedback themes or counter-arguments in a follow-up piece.",
                "evidence": f"{sentiment_data.get('negative', 0)}% of the {sample_size} analyzed comments expressed criticism or counter-points.",
                "goal": "Demonstrate responsiveness, clarify misunderstandings, and turn friction into engaging dialogue.",
                "confidence": "high",
                "limitations": "Only a sample of public comments was analyzed; tone may not represent silent viewers."
            })
        elif sample_size > 0 and audience_sentiment == "predominantly_positive":
            recs.append({
                "action": "Double down on this format or subtopic with a recurring series or part two.",
                "evidence": f"{sentiment_data.get('positive', 0)}% of analyzed comments showed strong positive community affinity.",
                "goal": "Capitalize on validated audience interest to build loyal viewership.",
                "confidence": "high",
                "limitations": "Sequels generally experience diminishing returns if format isn't refreshed."
            })
        else:
            recs.append({
                "action": "Pin a comment asking a specific polarizing or opinion-based question to initiate discussions.",
                "evidence": "Comment volume or audience sentiment distribution is moderate / neutral.",
                "goal": "Activate casual viewers into active comment contributors.",
                "confidence": "medium",
                "limitations": "Does not guarantee comment volume if total impressions remain low."
            })

        # Ensure between 3 and 5 grounded recommendations
        return recs[:4]

recommendation_engine = RecommendationEngine()

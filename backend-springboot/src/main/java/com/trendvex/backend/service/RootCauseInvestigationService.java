package com.trendvex.backend.service;

import com.trendvex.backend.service.PerformanceDiagnosisService.DiagnosedIssue;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RootCauseInvestigationService {

    public record InvestigatedFinding(
            DiagnosedIssue issue,
            List<String> possibleExplanations,
            List<String> missingInformation
    ) {}

    public InvestigatedFinding investigate(DiagnosedIssue issue) {
        return switch (issue.problemCategory()) {
            case "INCONSISTENT_PERFORMANCE" -> new InvestigatedFinding(
                    issue,
                    List.of(
                            "Some topics naturally draw much bigger crowds than others on your channel.",
                            "When you post and how long the title feels on mobile can shift early clicks.",
                            "Stronger opening moments in the first few seconds often keep people watching longer."
                    ),
                    List.of(
                            "Private YouTube Studio details like click-through rate and watch-time retention aren't visible from public links."
                    )
            );
            case "TOP_PERFORMER_IDENTIFIED" -> new InvestigatedFinding(
                    issue,
                    List.of(
                            "This topic hit a sweet spot with what your audience wanted to watch right now.",
                            "Early likes and comments likely helped it travel further across viewer feeds."
                    ),
                    List.of(
                            "Where viewers found the video (search, home feed, or shares) requires private channel access."
                    )
            );
            case "LOW_ENGAGEMENT" -> new InvestigatedFinding(
                    issue,
                    List.of(
                            "Viewers may have enjoyed watching without feeling nudged to leave a comment or reply.",
                            "Broader topics sometimes pull passive views with fewer active discussions."
                    ),
                    List.of(
                            "Private details like watch completion and returning viewers aren't publicly shared."
                    )
            );
            case "INSUFFICIENT_SAMPLE" -> new InvestigatedFinding(
                    issue,
                    List.of(
                            "Only a small handful of posts were available to compare so far."
                    ),
                    List.of(
                            "Add at least 3 videos or posts to unlock stronger side-by-side comparisons."
                    )
            );
            case "DATA_CONFLICT" -> new InvestigatedFinding(
                    issue,
                    List.of(
                            "Recent updates may reflect delayed platform counters catching up."
                    ),
                    List.of(
                            "Run a quick refresh shortly to confirm the latest numbers."
                    )
            );
            default -> new InvestigatedFinding(
                    issue,
                    List.of("Testing one small change on your next upload is the clearest way to learn what clicks."),
                    List.of("More recent uploads over time will sharpen these comparisons.")
            );
        };
    }
}

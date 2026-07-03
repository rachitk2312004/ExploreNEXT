package com.explorenext.trip.ai.export;

import com.explorenext.trip.ai.budget.BudgetBreakdown;
import com.explorenext.trip.ai.entity.AiPlannerSession;
import com.explorenext.trip.ai.itinerary.ItineraryActivity;
import com.explorenext.trip.ai.itinerary.ItineraryDayPlan;
import com.explorenext.trip.ai.integration.PlannerListingCard;
import com.explorenext.trip.ai.planner.TravelIntent;
import com.explorenext.trip.ai.repository.AiPlannerSessionRepository;
import com.explorenext.trip.exception.TripException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlanExportService {
    private final AiPlannerSessionRepository sessionRepository;

    @Transactional(readOnly = true)
    public String exportHtml(UUID sessionId, UUID userId) {
        AiPlannerSession session = loadOwned(sessionId, userId);
        if (session.getExportHtml() == null || session.getExportHtml().isBlank()) {
            throw new TripException("Plan export not available; run /plan first", HttpStatus.BAD_REQUEST);
        }
        return session.getExportHtml();
    }

    @Transactional(readOnly = true)
    public String exportHtmlByToken(String token) {
        AiPlannerSession session = sessionRepository.findByShareTokenAndDeletedFalse(token)
                .orElseThrow(() -> new TripException("Shared plan not found", HttpStatus.NOT_FOUND));
        if (session.getExportHtml() != null && !session.getExportHtml().isBlank()) {
            return session.getExportHtml();
        }
        throw new TripException("Plan export not available", HttpStatus.NOT_FOUND);
    }

    @Transactional
    public String exportShareLink(UUID sessionId, UUID userId) {
        AiPlannerSession session = loadOwned(sessionId, userId);
        if (session.getShareToken() == null || session.getShareToken().isBlank()) {
            session.setShareToken(UUID.randomUUID().toString().replace("-", ""));
            sessionRepository.save(session);
        }
        return session.getShareToken();
    }

    public String renderHtml(
            TravelIntent intent,
            BudgetBreakdown budget,
            List<ItineraryDayPlan> itinerary,
            List<PlannerListingCard> recommendations) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\">");
        sb.append("<title>ExploreNext Trip Plan — ").append(escape(intent.destination())).append("</title>");
        sb.append("<style>body{font-family:system-ui,sans-serif;max-width:800px;margin:2rem auto;padding:0 1rem;}");
        sb.append("h1,h2{color:#1a365d;} .day{border-left:3px solid #3182ce;padding-left:1rem;margin:1.5rem 0;}");
        sb.append(".activity{margin:0.5rem 0;} .budget table{width:100%;border-collapse:collapse;}");
        sb.append(".budget td,.budget th{border:1px solid #ddd;padding:0.5rem;}</style></head><body>");
        sb.append("<h1>Trip to ").append(escape(intent.destination())).append("</h1>");
        sb.append("<p>").append(intent.startDate()).append(" — ").append(intent.endDate());
        sb.append(" · ").append(intent.groupSize()).append(" travelers · Budget ₹").append(intent.budget()).append("</p>");

        sb.append("<h2>Budget breakdown</h2><div class=\"budget\"><table><tr><th>Category</th><th>Amount (INR)</th></tr>");
        for (var item : budget.items()) {
            sb.append("<tr><td>").append(escape(item.label())).append(" (").append(item.percent()).append("%)</td>");
            sb.append("<td>₹").append(item.amount()).append("</td></tr>");
        }
        sb.append("<tr><th>Total</th><th>₹").append(budget.totalBudget()).append("</th></tr></table></div>");

        sb.append("<h2>Itinerary</h2>");
        for (ItineraryDayPlan day : itinerary) {
            sb.append("<div class=\"day\"><h3>").append(escape(day.title())).append(" (").append(day.date()).append(")</h3>");
            for (ItineraryActivity act : day.activities()) {
                sb.append("<div class=\"activity\"><strong>").append(act.time()).append(" — ")
                        .append(escape(act.title())).append("</strong><br>");
                sb.append(escape(act.description()));
                if (act.bookingLink() != null) {
                    sb.append(" <a href=\"").append(escape(act.bookingLink())).append("\">Book</a>");
                }
                sb.append("</div>");
            }
            sb.append("</div>");
        }

        if (recommendations != null && !recommendations.isEmpty()) {
            sb.append("<h2>Recommendations</h2><ul>");
            for (PlannerListingCard card : recommendations) {
                sb.append("<li>").append(escape(card.getTitle()));
                if (card.getBookingLink() != null) {
                    sb.append(" — <a href=\"").append(escape(card.getBookingLink())).append("\">View</a>");
                }
                sb.append("</li>");
            }
            sb.append("</ul>");
        }

        sb.append("<footer><p>Generated by ExploreNext AI Travel Planner</p></footer>");
        sb.append("</body></html>");
        return sb.toString();
    }

    @Transactional
    public void saveExportHtml(AiPlannerSession session, String html) {
        session.setExportHtml(html);
        if (session.getShareToken() == null || session.getShareToken().isBlank()) {
            session.setShareToken(UUID.randomUUID().toString().replace("-", ""));
        }
        sessionRepository.save(session);
    }

    private AiPlannerSession loadOwned(UUID sessionId, UUID userId) {
        return sessionRepository.findByIdAndUserIdAndDeletedFalse(sessionId, userId)
                .orElseThrow(() -> new TripException("Planner session not found", HttpStatus.NOT_FOUND));
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}

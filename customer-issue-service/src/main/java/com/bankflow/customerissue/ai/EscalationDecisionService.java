package com.bankflow.customerissue.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bankflow.customerissue.utils.CustomerIssueConstants;

@Service
public class EscalationDecisionService {

    private static final Logger logger =
            LoggerFactory.getLogger(EscalationDecisionService.class);

    private final List<Pattern> escalationPatterns;

    public EscalationDecisionService() {

        List<Pattern> patterns = new ArrayList<>();

        for (String keyword : CustomerIssueConstants.ESCALATION_KEYWORDS) {

            if (keyword == null || keyword.isBlank()) {
                continue;
            }

            String normalizedKeyword = keyword.toLowerCase(Locale.ROOT);

            String regex = "(?<!\\w)"
                    + Pattern.quote(normalizedKeyword)
                    + "(?!\\w)";

            patterns.add(Pattern.compile(regex));
        }

        this.escalationPatterns = List.copyOf(patterns);
    }

    public EscalationDecision evaluate(String message) {

        if (message == null || message.isBlank()) {
            logger.debug("Escalation evaluation skipped for an empty message");
            return EscalationDecision.NOT_REQUIRED;
        }

        String normalizedMessage = message.toLowerCase(Locale.ROOT);

        for (Pattern pattern : escalationPatterns) {

            if (pattern.matcher(normalizedMessage).find()) {
                logger.info("Human support escalation required");
                return EscalationDecision.REQUIRED;
            }
        }

        logger.debug("Human support escalation not required");
        return EscalationDecision.NOT_REQUIRED;
    }
}
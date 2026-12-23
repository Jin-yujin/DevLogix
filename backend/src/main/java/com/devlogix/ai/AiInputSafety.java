package com.devlogix.ai;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;

import java.util.regex.Pattern;

public final class AiInputSafety {
    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)(password|passwd|api[_-]?key|secret|token)[\"']?\\s*[:=]"
                    + "|\\beyJ[\\w-]+\\.eyJ[\\w-]+\\.[\\w-]+"
                    + "|bearer\\s+\\S+"
                    + "|-----BEGIN [^-\\n]*PRIVATE KEY-----"
                    + "|\\bsk-[a-zA-Z0-9_-]{12,}"
    );

    private AiInputSafety() {}

    public static void rejectSensitive(String value) {
        if (value != null && SENSITIVE.matcher(value).find()) {
            throw new BusinessException(ErrorCode.AI_SENSITIVE_INPUT);
        }
    }
}

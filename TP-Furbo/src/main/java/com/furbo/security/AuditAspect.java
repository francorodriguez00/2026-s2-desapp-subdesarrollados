package com.furbo.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.OutputStream;
import java.security.Principal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.Collectors;

@Aspect
@Component
public class AuditAspect {

    private static final Logger auditLogger = LoggerFactory.getLogger("AUDIT_WS");

    @Autowired
    private ObjectMapper objectMapper;

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *) && execution(* com.furbo.controller..*(..))")
    public void controllerMethods() {}

    @Around("controllerMethods()")
    public Object auditControllerCall(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String user = extractUser(joinPoint.getArgs());
        String operation = extractOperation(joinPoint);
        String parameters = sanitizeParameters(joinPoint.getArgs());

        Object result = null;
        String resultStatus = "OK";
        Throwable thrownException = null;

        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable ex) {
            thrownException = ex;
            resultStatus = ex.getClass().getSimpleName();
            throw ex;
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            String logLine = String.format(
                    "user=%s operation=%s parameters=%s executionTimeMs=%d result=%s",
                    user, operation, parameters, duration, resultStatus
            );
            auditLogger.info(logLine);
        }
    }

    private String extractUser(Object[] args) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && auth.getPrincipal() != null) {
                Object principal = auth.getPrincipal();
                String username = null;
                if (principal instanceof String) {
                    username = (String) principal;
                } else if (principal instanceof org.springframework.security.core.userdetails.UserDetails) {
                    username = ((org.springframework.security.core.userdetails.UserDetails) principal).getUsername();
                } else {
                    username = principal.toString();
                }
                if (username != null && !username.isEmpty() && !username.equals("anonymous") && !username.equals("anonymousUser")) {
                    return username;
                }
            }
        } catch (Exception ignored) {}

        if (args != null) {
            for (Object arg : args) {
                if (arg != null) {
                    String extracted = extractEmailFromArg(arg);
                    if (extracted != null) {
                        return extracted;
                    }
                }
            }
        }

        return "anonymous";
    }

    private String extractEmailFromArg(Object arg) {
        try {
            JsonNode node = objectMapper.valueToTree(arg);
            if (node.isObject()) {
                if (node.has("email") && node.get("email").isTextual()) {
                    return node.get("email").asText();
                }
                if (node.has("username") && node.get("username").isTextual()) {
                    return node.get("username").asText();
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String extractOperation(ProceedingJoinPoint joinPoint) {
        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        String httpMethod = "UNKNOWN";
        String requestUri = "UNKNOWN";

        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                httpMethod = request.getMethod();
                requestUri = request.getRequestURI();
            }
        } catch (Exception ignored) {}

        return String.format("%s.%s [%s %s]", className, methodName, httpMethod, requestUri);
    }

    private String sanitizeParameters(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        return Arrays.stream(args)
                .map(this::sanitizeParam)
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private boolean isExcludedParamType(Object arg) {
        if (arg == null) return false;
        String className = arg.getClass().getName();
        String simpleName = arg.getClass().getSimpleName();
        return arg instanceof Principal ||
                arg instanceof Authentication ||
                arg instanceof HttpServletRequest ||
                arg instanceof HttpServletResponse ||
                arg instanceof MultipartFile ||
                arg instanceof InputStream ||
                arg instanceof OutputStream ||
                className.contains("HttpServletRequest") ||
                className.contains("HttpServletResponse") ||
                simpleName.equals("Principal") ||
                simpleName.equals("Authentication");
    }

    private String sanitizeParam(Object arg) {
        if (arg == null) {
            return "null";
        }
        if (isExcludedParamType(arg)) {
            return "[" + arg.getClass().getSimpleName() + "]";
        }
        try {
            JsonNode node = objectMapper.valueToTree(arg);
            sanitizeJsonNode(node);
            String jsonStr = objectMapper.writeValueAsString(node);
            return truncate(jsonStr, 500);
        } catch (Exception e) {
            String str = arg.toString();
            return truncate(str, 500);
        }
    }

    private void sanitizeJsonNode(JsonNode node) {
        if (node.isObject()) {
            ObjectNode objNode = (ObjectNode) node;
            Iterator<Map.Entry<String, JsonNode>> fields = objNode.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> entry = fields.next();
                String fieldName = entry.getKey().toLowerCase();
                if (isSensitiveField(fieldName)) {
                    objNode.put(entry.getKey(), "*****");
                } else {
                    sanitizeJsonNode(entry.getValue());
                }
            }
        } else if (node.isArray()) {
            ArrayNode arrNode = (ArrayNode) node;
            for (JsonNode item : arrNode) {
                sanitizeJsonNode(item);
            }
        }
    }

    private boolean isSensitiveField(String fieldName) {
        return fieldName.contains("password") ||
                fieldName.contains("token") ||
                fieldName.contains("secret") ||
                fieldName.contains("authorization") ||
                fieldName.contains("jwt");
    }

    private String truncate(String str, int maxLength) {
        if (str == null) return "null";
        return str.length() > maxLength ? str.substring(0, maxLength - 3) + "..." : str;
    }
}

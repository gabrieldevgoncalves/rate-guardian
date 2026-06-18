package com.rateguardian.annotation;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.SpelEvaluationException;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class SpelKeyResolver {

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ParameterNameDiscoverer discoverer = new DefaultParameterNameDiscoverer();
    private final Map<String, Expression> expressions = new ConcurrentHashMap<>();

    public String resolve(String expression, Method method, Object[] args, String fallback) {
        if (expression == null || expression.isBlank()) {
            return fallback;
        }
        EvaluationContext context = new MethodBasedEvaluationContext(null, method, args, discoverer);
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            context.setVariable("request", attributes.getRequest());
        }
        try {
            Object value = expressions.computeIfAbsent(expression, parser::parseExpression).getValue(context);
            return value == null ? fallback : value.toString();
        } catch (SpelEvaluationException ex) {
            return fallback;
        }
    }
}

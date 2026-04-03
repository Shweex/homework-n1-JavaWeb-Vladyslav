package com.example;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class TimeServlet extends HttpServlet {
    private static final String TIME_TEMPLATE = "time";
    private static final String COOKIE_LAST_TZ = "lastTimezone";
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'XXX", Locale.ROOT);

    private transient TemplateEngine templateEngine;

    @Override
    public void init() {
        this.templateEngine = createTemplateEngine();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String tzParam = req.getParameter("timezone");

        String timezoneRaw;
        if (tzParam != null && !tzParam.isBlank()) {
            timezoneRaw = tzParam.trim();
        } else {
            timezoneRaw = readCookie(req, COOKIE_LAST_TZ);
        }

        if (timezoneRaw == null || timezoneRaw.isBlank()) {
            timezoneRaw = "UTC";
        }

        ZoneOffset offset = parseUtcOffsetOrUtc(timezoneRaw);
        OffsetDateTime now = OffsetDateTime.ofInstant(Instant.now(), offset);
        String formatted = now.format(FORMATTER);

        if (tzParam != null && !tzParam.isBlank()) {
            Cookie cookie = new Cookie(COOKIE_LAST_TZ, normalizeTimezoneToken(timezoneRaw));
            cookie.setPath(req.getContextPath().isEmpty() ? "/" : req.getContextPath());
            cookie.setHttpOnly(true);
            cookie.setMaxAge(60 * 60 * 24 * 365);
            resp.addCookie(cookie);
        }

        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("text/html; charset=UTF-8");

        Context ctx = new Context(Locale.ROOT);
        ctx.setVariable("time", formatted);

        templateEngine.process(TIME_TEMPLATE, ctx, resp.getWriter());
    }

    static ZoneOffset parseUtcOffsetOrUtc(String timezoneToken) {
        String token = normalizeTimezoneToken(timezoneToken);
        if ("UTC".equalsIgnoreCase(token) || "Z".equalsIgnoreCase(token)) {
            return ZoneOffset.UTC;
        }

        String offsetStr = token.substring(3); // after "UTC"
        return ZoneOffset.of(offsetStr);
    }

    static String normalizeTimezoneToken(String timezoneToken) {
        String t = timezoneToken.trim();
        t = t.replace(" ", "+");
        if (t.equalsIgnoreCase("utc")) {
            return "UTC";
        }
        if (t.regionMatches(true, 0, "utc", 0, 3) && t.length() > 3) {
            return "UTC" + t.substring(3);
        }
        return t;
    }

    private static String readCookie(HttpServletRequest req, String name) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    private static TemplateEngine createTemplateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false);

        TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}

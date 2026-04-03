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
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.TimeZone;

public class TimeServlet extends HttpServlet {
    private static final String TIME_TEMPLATE = "time";
    private static final String COOKIE_LAST_TZ = "lastTimezone";
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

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

        String timezoneToken = normalizeTimezoneToken(timezoneRaw);
        if (timezoneToken == null) timezoneToken = "UTC";

        String tzLabel = displayLabel(timezoneToken);
        ZoneId zoneId = toZoneId(timezoneToken);
        String formatted = LocalDateTime.now(zoneId).format(DATE_TIME) + " " + tzLabel;

        if (tzParam != null && !tzParam.isBlank()) {
            Cookie cookie = new Cookie(COOKIE_LAST_TZ, timezoneToken);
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

    static ZoneId toZoneId(String timezoneToken) {
        if ("UTC".equalsIgnoreCase(timezoneToken)) {
            return ZoneId.of("UTC");
        }

        String offset = timezoneToken.substring(3); // after "UTC"
        TimeZone tz = TimeZone.getTimeZone("GMT" + offset);
        return tz.toZoneId();
    }

    static String displayLabel(String timezoneToken) {
        if ("UTC".equalsIgnoreCase(timezoneToken)) return "UTC";
        return timezoneToken;
    }

    static String normalizeTimezoneToken(String timezoneToken) {
        if (timezoneToken == null) return null;
        String t = timezoneToken.trim();
        if (t.isEmpty()) return null;

        // In URLs '+' can arrive as space depending on encoding
        t = t.replace(" ", "+");

        if (t.equalsIgnoreCase("utc")) {
            return "UTC";
        }
        if (t.regionMatches(true, 0, "utc", 0, 3) && t.length() > 3) {
            return "UTC" + t.substring(3);
        }

        if (t.regionMatches(true, 0, "gmt", 0, 3)) {
            // normalize to UTC-based token for this homework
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

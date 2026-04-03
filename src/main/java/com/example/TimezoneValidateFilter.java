package com.example;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.TimeZone;

public class TimezoneValidateFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        String tzParam = req.getParameter("timezone");
        if (tzParam == null || tzParam.isBlank()) {
            chain.doFilter(req, res);
            return;
        }

        try {
            String token = TimeServlet.normalizeTimezoneToken(tzParam);
            if (token == null || !token.regionMatches(true, 0, "UTC", 0, 3)) {
                reject(res);
                return;
            }
            if (token.length() == 3) {
                chain.doFilter(req, res);
                return;
            }

            String offsetStr = token.substring(3);
            TimeZone tz = TimeZone.getTimeZone("GMT" + offsetStr);
            // For invalid IDs Java returns GMT(0) — treat this as invalid for non-zero offsets
            String expectedId = "GMT" + offsetStr;
            boolean looksInvalid = "GMT".equals(tz.getID()) && !"GMT".equalsIgnoreCase(expectedId);
            if (looksInvalid) {
                reject(res);
                return;
            }

            chain.doFilter(req, res);
        } catch (RuntimeException ex) {
            reject(res);
        }
    }

    private static void reject(HttpServletResponse res) throws IOException {
        res.setStatus(400);
        res.setCharacterEncoding("UTF-8");
        res.setContentType("text/html; charset=UTF-8");
        res.getWriter().write("Invalid timezone");
    }
}

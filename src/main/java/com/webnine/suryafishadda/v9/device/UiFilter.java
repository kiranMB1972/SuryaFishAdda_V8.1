package com.webnine.suryafishadda.v9.device;

import com.webnine.suryafishadda.v2.processlog.ProcessLog;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** V9.0: one address for everybody. "/" gives PCs the React page (static/index.html) and phones / tablets the React Native page (static/m/index.html). */
@Component
@Order(20)
public class UiFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean home = path.equals("/") || path.equals("/index.html"), mobile = path.equals("/m") || path.equals("/m/");
        if (home || mobile) {
            res.setHeader("Vary", "User-Agent");
            res.setHeader("Cache-Control", "no-cache");                       // a new release is seen at once; the big files have their own hashed names
            if (mobile || UiRules.nativeUi(req.getHeader("User-Agent"), req.getParameter("ui"))) {
                ProcessLog.info(ProcessLog.JAVA, "ui.native", "phone / tablet -> React Native screens");
                req.getRequestDispatcher("/m/index.html").forward(req, res);
                return;
            }
        }
        chain.doFilter(req, res);
    }
}

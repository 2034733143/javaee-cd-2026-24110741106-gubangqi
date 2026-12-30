package com.jubensha.filter;

import com.jubensha.model.User;
import com.jubensha.util.WebUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** 后台权限校验。 */
@WebFilter(urlPatterns = "/admin/*")
public class AdminFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(AdminFilter.class.getName());

    @Override
    public void init(FilterConfig filterConfig) {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        User user = WebUtil.currentUser(req);
        if (user == null) {
            LOG.log(Level.INFO, "后台访问被拦截(未登录): {0} {1}", new Object[]{req.getMethod(), req.getRequestURI()});
            WebUtil.flash(req, "warning", "请先以管理员身份登录");
            resp.sendRedirect(req.getContextPath() + "/login?redirect=" + WebUtil.loginRedirect(req));
            return;
        }
        if (!user.isAdmin()) {
            LOG.log(Level.WARNING, "后台访问被拒绝(非管理员): user={0} {1} {2}",
                    new Object[]{user.getUsername(), req.getMethod(), req.getRequestURI()});
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            WebUtil.forward(req, resp, "error");
            return;
        }
        chain.doFilter(request, response);
    }
}

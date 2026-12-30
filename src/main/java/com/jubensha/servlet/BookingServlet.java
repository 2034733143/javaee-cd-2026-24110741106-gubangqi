package com.jubensha.servlet;

import com.jubensha.dao.BookingDao;
import com.jubensha.dao.ScriptDao;
import com.jubensha.dao.SessionDao;
import com.jubensha.model.Booking;
import com.jubensha.model.GameSession;
import com.jubensha.model.Script;
import com.jubensha.model.User;
import com.jubensha.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;

/** 预约下单：GET 显示表单，POST 创建预约。 */
@WebServlet("/booking")
public class BookingServlet extends HttpServlet {

    private static final int MIN_PLAYERS = 1;
    private static final int MAX_PLAYERS = 10;
    private static final String PHONE_PATTERN = "1[3-9]\\d{9}";

    private final SessionDao sessionDao = new SessionDao();
    private final ScriptDao scriptDao = new ScriptDao();
    private final BookingDao bookingDao = new BookingDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        int sessionId = WebUtil.intParam(req, "sessionId", 0);
        try {
            GameSession session = sessionDao.findById(sessionId);
            if (session == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "场次不存在");
                return;
            }
            User user = WebUtil.currentUser(req);
            renderForm(req, resp, session, user.getDisplayName(), user.getPhone(), 1, "");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        User user = WebUtil.currentUser(req);
        int sessionId = WebUtil.intParam(req, "sessionId", 0);
        int playerCount = WebUtil.intParam(req, "playerCount", 1);
        String contactName = WebUtil.param(req, "contactName");
        String contactPhone = WebUtil.param(req, "contactPhone");
        String remark = WebUtil.param(req, "remark");

        try {
            GameSession session = sessionDao.findById(sessionId);
            if (session == null) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "场次不存在");
                return;
            }
            validate(playerCount, contactName, contactPhone);
            Booking booking = buildBooking(user, sessionId, playerCount, contactName, contactPhone, remark);
            bookingDao.create(booking);
            WebUtil.flash(req, "success", "预约提交成功，编号 " + booking.getCode() + "，请在“我的预约”中查看");
            resp.sendRedirect(req.getContextPath() + "/my/bookings");
        } catch (Exception e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("defaultName", contactName);
            req.setAttribute("defaultPhone", contactPhone);
            req.setAttribute("playerCount", playerCount);
            req.setAttribute("remark", remark);
            try {
                GameSession session = sessionDao.findById(sessionId);
                if (session == null) {
                    WebUtil.forward(req, resp, "booking_form");
                    return;
                }
                renderFormData(req, session);
            } catch (Exception ignored) {
                // 回显失败时仅展示错误信息
            }
            WebUtil.forward(req, resp, "booking_form");
        }
    }

    /** 表单校验：人数、联系人、手机号。 */
    private void validate(int playerCount, String contactName, String contactPhone) {
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException("预约人数需在 " + MIN_PLAYERS + "-" + MAX_PLAYERS + " 人之间");
        }
        if (contactName == null || contactName.trim().isEmpty()) {
            throw new IllegalArgumentException("请填写联系人姓名");
        }
        if (contactPhone == null || !contactPhone.matches(PHONE_PATTERN)) {
            throw new IllegalArgumentException("请填写正确的 11 位手机号");
        }
    }

    /** 组装预约对象，金额由 DAO 按场次单价计算。 */
    private Booking buildBooking(User user, int sessionId, int playerCount,
                                 String contactName, String contactPhone, String remark) {
        Booking booking = new Booking();
        booking.setSessionId(sessionId);
        booking.setUserId(user.getId());
        booking.setPlayerCount(playerCount);
        booking.setContactName(contactName.trim());
        booking.setContactPhone(contactPhone);
        booking.setRemark(remark == null ? "" : remark);
        booking.setAmount(BigDecimal.ZERO);
        return booking;
    }

    /** 渲染预约表单（含剧本信息与默认值）。 */
    private void renderForm(HttpServletRequest req, HttpServletResponse resp, GameSession session,
                            String defaultName, String defaultPhone, int playerCount, String remark)
            throws Exception {
        renderFormData(req, session);
        req.setAttribute("defaultName", defaultName);
        req.setAttribute("defaultPhone", defaultPhone);
        req.setAttribute("playerCount", playerCount);
        req.setAttribute("remark", remark);
        WebUtil.forward(req, resp, "booking_form");
    }

    /** 只装载场次与关联剧本，供正常渲染与错误回显复用。 */
    private void renderFormData(HttpServletRequest req, GameSession session) throws Exception {
        req.setAttribute("gameSession", session);
        Script script = scriptDao.findById(session.getScriptId());
        req.setAttribute("script", script);
    }
}

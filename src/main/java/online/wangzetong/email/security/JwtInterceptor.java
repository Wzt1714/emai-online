package online.wangzetong.email.security;

import lombok.RequiredArgsConstructor;
import online.wangzetong.email.common.BusinessException;
import online.wangzetong.email.common.Constants;
import online.wangzetong.email.common.ResultCode;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Component
@RequiredArgsConstructor
public class JwtInterceptor implements HandlerInterceptor {
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader(Constants.AUTH_HEADER);
        if (header == null || !header.startsWith(Constants.BEARER_PREFIX)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录状态无效，请重新登录");
        }
        String token = header.substring(Constants.BEARER_PREFIX.length()).trim();
        Long userId;
        try {
            userId = jwtTokenProvider.parseUserId(token);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录状态已过期或无效");
        }
        request.setAttribute(Constants.USER_ID_ATTRIBUTE, userId);
        return true;
    }
}

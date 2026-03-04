package mg.etu3273.framework.auth;

import java.lang.reflect.Method;
import java.util.Arrays;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import mg.etu3273.framework.annotation.Auth;
import mg.etu3273.framework.annotation.Role;


public class AuthorizationChecker {
 
    public static AuthorizationResult checkAuthorization(Method method, HttpServletRequest request) {
        
        Auth authAnnotation = method.getAnnotation(Auth.class);
        Role roleAnnotation = method.getAnnotation(Role.class);
        
        if (authAnnotation == null && roleAnnotation == null) {
            return AuthorizationResult.authorized();
        }
        
        HttpSession session = request.getSession(false);
        UserSession userSession = getUserSession(session);
        
        if (roleAnnotation != null) {
            if (userSession == null) {
                String loginUrl = roleAnnotation.loginUrl();
                System.out.println("    @Role détecté mais utilisateur non connecté → redirection vers " + loginUrl);
                return AuthorizationResult.notAuthenticated(loginUrl);
            }
            
            String[] requiredRoles = roleAnnotation.value();
            boolean hasRequiredRole = hasAnyRole(userSession, requiredRoles);
            
            if (!hasRequiredRole) {
                String forbiddenUrl = roleAnnotation.forbiddenUrl();
                System.out.println("    Rôle requis: " + Arrays.toString(requiredRoles) + 
                                   " | Rôles utilisateur: " + Arrays.toString(userSession.getRoles()) +
                                   " → ACCÈS REFUSÉ");
                return AuthorizationResult.forbidden(forbiddenUrl, Arrays.toString(requiredRoles));
            }
            
            System.out.println("    Rôle vérifié: " + Arrays.toString(requiredRoles) + " OK");
            return AuthorizationResult.authorized();
        }
        
        if (authAnnotation != null) {
            if (userSession == null) {
                String loginUrl = authAnnotation.loginUrl();
                System.out.println("    @Auth détecté mais utilisateur non connecté → redirection vers " + loginUrl);
                return AuthorizationResult.notAuthenticated(loginUrl);
            }
            
            System.out.println("    Utilisateur authentifié: " + userSession.getLogin());
            return AuthorizationResult.authorized();
        }
        
        return AuthorizationResult.authorized();
    }
    

    private static UserSession getUserSession(HttpSession session) {
        if (session == null) {
            return null;
        }
        
        Object obj = session.getAttribute(UserSession.SESSION_KEY);
        
        if (obj instanceof UserSession) {
            return (UserSession) obj;
        }
        
        return null;
    }
    

    private static boolean hasAnyRole(UserSession userSession, String[] requiredRoles) {
        if (userSession == null || requiredRoles == null || requiredRoles.length == 0) {
            return false;
        }
        
        for (String requiredRole : requiredRoles) {
            if (userSession.hasRole(requiredRole)) {
                return true;
            }
        }
        
        return false;
    }
    

    public static boolean requiresAuthentication(Method method) {
        return method.isAnnotationPresent(Auth.class) || method.isAnnotationPresent(Role.class);
    }
    
    public static String getLoginUrl(Method method) {
        Auth auth = method.getAnnotation(Auth.class);
        if (auth != null) {
            return auth.loginUrl();
        }
        
        Role role = method.getAnnotation(Role.class);
        if (role != null) {
            return role.loginUrl();
        }
        
        return "/login";
    }
}

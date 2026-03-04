package mg.etu3273.framework.auth;


public class AuthorizationResult {
    
    public enum Status {
        AUTHORIZED,
        NOT_AUTHENTICATED,
        FORBIDDEN
    }
    
    private final Status status;
    private final String redirectUrl;
    private final String message;
    
    private AuthorizationResult(Status status, String redirectUrl, String message) {
        this.status = status;
        this.redirectUrl = redirectUrl;
        this.message = message;
    }
    

    public static AuthorizationResult authorized() {
        return new AuthorizationResult(Status.AUTHORIZED, null, null);
    }
 
    public static AuthorizationResult notAuthenticated(String loginUrl) {
        return new AuthorizationResult(Status.NOT_AUTHENTICATED, loginUrl, 
            "Vous devez être connecté pour accéder à cette page.");
    }

    public static AuthorizationResult forbidden(String forbiddenUrl, String requiredRole) {
        String msg = "Accès interdit. Rôle requis : " + requiredRole;
        return new AuthorizationResult(Status.FORBIDDEN, forbiddenUrl, msg);
    }
    
    public Status getStatus() {
        return status;
    }
    
    public String getRedirectUrl() {
        return redirectUrl;
    }
    
    public String getMessage() {
        return message;
    }
    
    public boolean isAuthorized() {
        return status == Status.AUTHORIZED;
    }
    
    public boolean requiresRedirect() {
        return redirectUrl != null && !redirectUrl.isEmpty();
    }
}

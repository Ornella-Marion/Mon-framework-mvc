package mg.etu3273.framework.auth;


public interface UserSession {
    
   
    String SESSION_KEY = "userSession";
    
   
    String getLogin();
    
   
    String[] getRoles();
    
    boolean hasRole(String role);
}

package mg.etu3273.framework.utils;

import jakarta.servlet.http.HttpSession;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

public class SessionManager {
    private final HttpSession session;
    
    public SessionManager(HttpSession session) {
        this.session = session;
    }
    
    public void set(String key, Object value) {
        session.setAttribute(key, value);
    }
    
    @SuppressWarnings("unchecked")
    public <T> T get(String key) {
        return (T) session.getAttribute(key);
    }
    
    @SuppressWarnings("unchecked")
    public <T> T get(String key, T defaultValue) {
        T value = (T) session.getAttribute(key);
        return value != null ? value : defaultValue;
    }
    
    public void remove(String key) {
        session.removeAttribute(key);
    }
    
    public boolean has(String key) {
        return session.getAttribute(key) != null;
    }
    
    public Map<String, Object> getAll() {
        Map<String, Object> data = new HashMap<>();
        Enumeration<String> keys = session.getAttributeNames();
        while (keys.hasMoreElements()) {
            String key = keys.nextElement();
            data.put(key, session.getAttribute(key));
        }
        return data;
    }
    
    public void clear() {
        Enumeration<String> keys = session.getAttributeNames();
        while (keys.hasMoreElements()) {
            session.removeAttribute(keys.nextElement());
        }
    }
    
    public void invalidate() {
        session.invalidate();
    }
    
    public String getId() {
        return session.getId();
    }
    
    public void flash(String message) {
        set("_flash_message", message);
    }
    
    public String getFlash() {
        String message = get("_flash_message");
        remove("_flash_message");
        return message;
    }
    
    public void setTimeout(int seconds) {
        session.setMaxInactiveInterval(seconds);
    }
}
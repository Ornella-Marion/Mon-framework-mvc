package mg.etu3273.framework;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mg.etu3273.framework.annotation.RestAPI;
import mg.etu3273.framework.auth.AuthorizationChecker;
import mg.etu3273.framework.auth.AuthorizationResult;
import mg.etu3273.framework.scanner.Mapping;
import mg.etu3273.framework.scanner.PackageScanner;
import mg.etu3273.framework.utils.JsonResponse;
import mg.etu3273.framework.utils.ResponseHandler;

@MultipartConfig  
public class FrontServlet extends HttpServlet {    
    private static final String URL_MAPPINGS_KEY = "framework.urlMappings";
    private RequestDispatcher defaultDispatcher;

    @Override
    public void init() throws ServletException {
        defaultDispatcher = getServletContext().getNamedDispatcher("default");
        
        try {
            Map<String,  List<Mapping>> urlMappings = PackageScanner.scanAllClasspath();
            getServletContext().setAttribute(URL_MAPPINGS_KEY, urlMappings);
        } catch (Exception e) {
            throw new ServletException("Erreur lors du scan des controlleurs", e);
        }
    }
    
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
     
        String httpMethod = request.getMethod(); 

        if (getServletContext().getResource(path) != null) {
            defaultDispatcher.forward(request, response);
            return;
        }

        @SuppressWarnings("unchecked")
        Map<String, List<Mapping>> urlMappings = (Map<String, List<Mapping>>) 
            getServletContext().getAttribute(URL_MAPPINGS_KEY);
        
        if (urlMappings == null) {
            throw new ServletException("URL Mappings non initialisé dans ServletContext");
        }

        if (path.equals("/") || path.isEmpty()) {
            System.out.println("    URL racine détectée");

            Mapping mapping = Mapping.findMapping("/", httpMethod, urlMappings);

            if (mapping != null) {
                System.out.println("    Mapping trouvé pour '/'");
                handleControllerMethod(request, response, mapping, "/");
            } else {
                System.out.println("    Aucun mapping pour '/', vérification des ressources statiques...");
                
                // Vérifier si une ressource index.html existe
                if (getServletContext().getResource("/index.html") != null) {
                    System.out.println("    Redirection vers /index.html");
                    defaultDispatcher.forward(request, response);
                } else {
                    System.out.println("    Aucune ressource trouvée");
                    ResponseHandler.send404Response(request, response, "/", httpMethod, urlMappings);
                }
            }
            return;
        }

         if (getServletContext().getResource(path) != null) {
            System.out.println("    Ressource statique trouvée: " + path);
            defaultDispatcher.forward(request, response);
            return;
        }
        
        Mapping mapping = Mapping.findMapping(path, httpMethod, urlMappings);

        if (mapping != null) {
            handleControllerMethod(request, response, mapping, path);
        } else {
            ResponseHandler.send404Response(request, response, path, httpMethod, urlMappings);
        }
    }
    
    private void handleControllerMethod(HttpServletRequest request, HttpServletResponse response, Mapping mapping,
                                       String requestedUrl) throws IOException, ServletException {
        try {
            if (mapping.hasDynamicParams()) {
                List<String> paramValues = mapping.extractParamValues(requestedUrl);
                if (!paramValues.isEmpty()) {
                    System.out.println("    Valeurs extraites: " + paramValues);
                }
            }

            Class<?> clazz = Class.forName(mapping.getClassName());
            Object controllerInstance = clazz.getDeclaredConstructor().newInstance();
            Method method = mapping.getMethod();

            // SPRINT 11-bis : Vérification de l'authentification et des rôles
            AuthorizationResult authResult = AuthorizationChecker.checkAuthorization(method, request);
            if (!authResult.isAuthorized()) {
                handleUnauthorized(request, response, authResult);
                return;
            }

            boolean isRestAPI = method.isAnnotationPresent(RestAPI.class);

             if (isRestAPI) {
                System.out.println("    Mode API REST détecté pour: " + method.getName());
            }


            Object[] methodArgs = mapping.prepareMethodArguments(request, response, requestedUrl);
            Object result = method.invoke(controllerInstance, methodArgs);

            if (isRestAPI) {
                JsonResponse jsonResponse =  ResponseHandler.prepareJsonResponse(result);
                ResponseHandler.sendJsonResponse(response, jsonResponse);
                return;
            }

            if (result == null) {
                ResponseHandler.sendSimpleResponse(response, "La méthode a retourné NULL");
            } else if (result instanceof String) {
                ResponseHandler.sendSimpleResponse(response, (String) result);
            } else if (result instanceof ModelView) {
                ResponseHandler.forwardToView(request, response, (ModelView) result);
            } else {
                 ResponseHandler.sendSimpleResponse(response, result.toString());
            }
            
        } catch(Exception e) {
            e.printStackTrace();
            ResponseHandler.sendErrorResponse(response, e, mapping);
        }
    }
    
    /**
     * Gère les cas d'accès non autorisé (non authentifié ou rôle insuffisant).
     */
    private void handleUnauthorized(HttpServletRequest request, HttpServletResponse response,
                                   AuthorizationResult authResult) throws IOException {
        String contextPath = request.getContextPath();
        
        switch (authResult.getStatus()) {
            case NOT_AUTHENTICATED:
                // Sauvegarder l'URL demandée pour redirection après login
                String requestedUrl = request.getRequestURI();
                request.getSession().setAttribute("_redirect_after_login", requestedUrl);
                
                // Rediriger vers la page de login
                String loginUrl = authResult.getRedirectUrl();
                if (loginUrl != null && !loginUrl.isEmpty()) {
                    System.out.println("    Redirection vers: " + contextPath + loginUrl);
                    response.sendRedirect(contextPath + loginUrl);
                } else {
                    ResponseHandler.send403Response(response, authResult.getMessage());
                }
                break;
                
            case FORBIDDEN:
                // Utilisateur connecté mais pas le bon rôle
                if (authResult.requiresRedirect()) {
                    System.out.println("    Redirection vers: " + contextPath + authResult.getRedirectUrl());
                    response.sendRedirect(contextPath + authResult.getRedirectUrl());
                } else {
                    ResponseHandler.send403Response(response, authResult.getMessage());
                }
                break;
                
            default:
                break;
        }
    }
  
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        service(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        service(request, response);
    }
}
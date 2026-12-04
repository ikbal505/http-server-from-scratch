import java.util.HashMap;
import java.util.Map;

public class Router {
    private final Map<String, Handler> routes = new HashMap<>();

    public void get(String path, Handler handler) {
        routes.put(path, handler);
    }

    public HttpResponse handle(HttpRequest request) {
        if (!request.getMethod().equals("GET")) {
            return HttpResponse.methodNotAllowed();
        }

        Handler handler = routes.get(request.getPath());
        if (handler == null) {
            return HttpResponse.notFound();
        }

        try {
            return handler.handle(request);
        } catch (RuntimeException e) {
            System.out.println("Handler error on " + request.getPath() + ": " + e);
            return HttpResponse.serverError();
        }
    }
}

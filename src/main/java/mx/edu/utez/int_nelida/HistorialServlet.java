package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.int_nelida.Adicionales.Consulta;
import mx.edu.utez.int_nelida.Adicionales.Pila;

import java.io.IOException;

@WebServlet(name = "HistorialServlet", urlPatterns = "/historial")
public class HistorialServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SigouamStore.inicializar(getServletContext());
        String accion = request.getParameter("accion");
        Pila<Consulta> historial = SigouamStore.historial(getServletContext());

        if ("pop".equals(accion) && !historial.isEmpty()) {
            // Retira del tope para reevaluar
            Consulta c = historial.pop();
            request.getSession().setAttribute("consultaReevaluar", c);
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=historial");
    }
}

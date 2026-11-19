package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.int_nelida.Adicionales.*;

import java.io.IOException;

@WebServlet(name = "FarmaciaServlet", urlPatterns = "/farmacia")
public class FarmaciaServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        SigouamStore.inicializar(getServletContext());

        String accion = request.getParameter("accion");
        if ("despachar".equals(accion)) {
            despachar();
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=farmacia");
    }

    private void despachar() {
        Cola<Receta> cola = SigouamStore.colaFarmacia(getServletContext());
        if (cola.estaVacia()) return;

        Receta receta = cola.atender();
        receta.setEstado("despachada");

        // Descontar inventario
        Lista<AccionClinica> items = receta.getItems();
        for (int i = 0; i < items.tamanio(); i++) {
            AccionClinica item = items.obtener(i);
            Medicamento med = SigouamStore.buscarMedicamentoPorNombre(
                    getServletContext(), item.getDescripcion());
            if (med != null) {
                int nueva = med.getCantidad() - Math.max(1, item.getCantidad());
                med.setCantidad(Math.max(0, nueva));
            }
        }
    }
}

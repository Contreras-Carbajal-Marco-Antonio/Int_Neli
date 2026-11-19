package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.int_nelida.Adicionales.Lista;
import mx.edu.utez.int_nelida.Adicionales.Medicamento;

import java.io.IOException;

@WebServlet(name = "MedicamentoServlet", urlPatterns = "/medicamento")
public class MedicamentoServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        SigouamStore.inicializar(getServletContext());

        String accion = request.getParameter("accion");
        if (accion == null) accion = "";

        switch (accion) {
            case "crear":
                crear(request);
                break;
            case "actualizar":
                actualizar(request);
                break;
            case "eliminar":
                eliminar(request);
                break;
            default:
                break;
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=admin");
    }

    private void crear(HttpServletRequest request) {
        String nombre = trim(request.getParameter("nombre"));
        String categoria = trim(request.getParameter("categoria"));
        String caducidad = trim(request.getParameter("caducidad"));
        int cantidad = parseInt(request.getParameter("cantidad"), 0);

        if (nombre.isEmpty()) return;

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_MEDICAMENTO);
        Medicamento m = new Medicamento(id, nombre, cantidad, categoria, caducidad);
        SigouamStore.medicamentos(getServletContext()).agregar(m);
    }

    private void actualizar(HttpServletRequest request) {
        int id = parseInt(request.getParameter("id"), -1);
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id);
        if (idx < 0) return;

        Lista<Medicamento> lista = SigouamStore.medicamentos(getServletContext());
        Medicamento m = lista.obtener(idx);

        String nombre = trim(request.getParameter("nombre"));
        String categoria = trim(request.getParameter("categoria"));
        String caducidad = trim(request.getParameter("caducidad"));
        int cantidad = parseInt(request.getParameter("cantidad"), m.getCantidad());

        if (!nombre.isEmpty()) m.setNombre(nombre);
        if (!categoria.isEmpty()) m.setCategoria(categoria);
        if (!caducidad.isEmpty()) m.setCaducidad(caducidad);
        m.setCantidad(cantidad);
        lista.reemplazar(idx, m);
    }

    private void eliminar(HttpServletRequest request) {
        int id = parseInt(request.getParameter("id"), -1);
        int idx = SigouamStore.indiceMedicamento(getServletContext(), id);
        if (idx >= 0) {
            SigouamStore.medicamentos(getServletContext()).eliminarEn(idx);
        }
    }

    private static String trim(String v) {
        return v == null ? "" : v.trim();
    }

    private static int parseInt(String v, int def) {
        try {
            return Integer.parseInt(v);
        } catch (Exception e) {
            return def;
        }
    }
}

package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.int_nelida.Adicionales.ColaPrioridad;
import mx.edu.utez.int_nelida.Adicionales.Consulta;
import mx.edu.utez.int_nelida.Adicionales.Paciente;

import java.io.IOException;

@WebServlet(name = "TriageServlet", urlPatterns = "/triage")
public class TriageServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        SigouamStore.inicializar(getServletContext());

        String accion = request.getParameter("accion");
        if (accion == null) accion = "";

        switch (accion) {
            case "registrar":
                registrar(request);
                break;
            case "actualizar":
                actualizar(request);
                break;
            case "eliminar":
                eliminar(request);
                break;
            case "llamar":
                llamar(request);
                break;
            default:
                break;
        }

        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=triage");
    }

    private void registrar(HttpServletRequest request) {
        String nombre = trim(request.getParameter("nombre"));
        String genero = trim(request.getParameter("genero"));
        String motivo = trim(request.getParameter("motivo"));
        int edad = parseInt(request.getParameter("edad"), 0);
        int prioridad = parseInt(request.getParameter("prioridad"), 2);

        if (nombre.isEmpty() || edad <= 0) return;

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_PACIENTE);
        Paciente p = new Paciente(id, nombre, edad, genero, motivo, prioridad);
        SigouamStore.colaTriage(getServletContext()).agregar(p);
    }

    private void actualizar(HttpServletRequest request) {
        int id = parseInt(request.getParameter("id"), -1);
        if (id < 0) return;

        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext());
        Paciente existente = cola.buscarPorId(id);
        if (existente == null) return;

        String nombre = trim(request.getParameter("nombre"));
        String genero = trim(request.getParameter("genero"));
        String motivo = trim(request.getParameter("motivo"));
        int edad = parseInt(request.getParameter("edad"), existente.getEdad());
        int prioridad = parseInt(request.getParameter("prioridad"), existente.getPrioridad());

        existente.setNombre_o_curp(nombre.isEmpty() ? existente.getNombre_o_curp() : nombre);
        existente.setGenero(genero.isEmpty() ? existente.getGenero() : genero);
        existente.setMotivo(motivo.isEmpty() ? existente.getMotivo() : motivo);
        existente.setEdad(edad);
        existente.setPrioridad(prioridad);
        cola.actualizar(existente);
    }

    private void eliminar(HttpServletRequest request) {
        int id = parseInt(request.getParameter("id"), -1);
        if (id < 0) return;
        SigouamStore.colaTriage(getServletContext()).eliminarPorId(id);
    }

    private void llamar(HttpServletRequest request) {
        ColaPrioridad cola = SigouamStore.colaTriage(getServletContext());
        if (cola.estaVacia()) return;

        String consultorio = trim(request.getParameter("consultorio"));
        if (consultorio.isEmpty()) consultorio = "Consultorio 02";

        Paciente siguiente = cola.atender();
        siguiente.setConsultorio(consultorio);
        SigouamStore.setPacienteEnAtencion(getServletContext(), siguiente);

        Consulta borrador = new Consulta(
                SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA),
                siguiente);
        SigouamStore.setConsultaBorrador(getServletContext(), borrador);
        SigouamStore.deshacer(getServletContext()).vaciar();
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

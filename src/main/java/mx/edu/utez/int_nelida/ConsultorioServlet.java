package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mx.edu.utez.int_nelida.Adicionales.*;

import java.io.IOException;
import java.time.LocalDateTime;

@WebServlet(name = "ConsultorioServlet", urlPatterns = "/consultorio")
public class ConsultorioServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        SigouamStore.inicializar(getServletContext());

        String accion = request.getParameter("accion");
        if (accion == null) accion = "";

        switch (accion) {
            case "agregar_accion":
                agregarAccion(request);
                break;
            case "deshacer":
                deshacer();
                break;
            case "guardar_borrador":
                guardarBorrador(request);
                break;
            case "finalizar":
                finalizar(request);
                break;
            default:
                break;
        }

        String vista = "finalizar".equals(accion) ? "historial" : "consultorio";
        response.sendRedirect(request.getContextPath() + "/index.jsp?vista=" + vista);
    }

    private void agregarAccion(HttpServletRequest request) {
        Paciente enAtencion = SigouamStore.pacienteEnAtencion(getServletContext());
        if (enAtencion == null) return;

        String tipo = trim(request.getParameter("tipo"));
        String descripcion = trim(request.getParameter("descripcion"));
        String dosis = trim(request.getParameter("dosis"));
        String frecuencia = trim(request.getParameter("frecuencia"));
        int cantidad = parseInt(request.getParameter("cantidad"), 1);

        if (descripcion.isEmpty()) return;
        if (tipo.isEmpty()) tipo = "medicamento";

        int id = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_ACCION);
        AccionClinica accion = new AccionClinica(id, tipo, descripcion, dosis, frecuencia, cantidad);
        SigouamStore.deshacer(getServletContext()).push(accion);
        guardarCamposClinicos(request);
    }

    private void deshacer() {
        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext());
        if (!pila.isEmpty()) {
            pila.pop();
        }
    }

    private void guardarBorrador(HttpServletRequest request) {
        guardarCamposClinicos(request);
    }

    private void finalizar(HttpServletRequest request) {
        Paciente paciente = SigouamStore.pacienteEnAtencion(getServletContext());
        if (paciente == null) return;

        guardarCamposClinicos(request);
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext());
        if (consulta == null) {
            consulta = new Consulta(
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA),
                    paciente);
        }

        Pila<AccionClinica> pila = SigouamStore.deshacer(getServletContext());
        Lista<AccionClinica> acciones = new Lista<>();
        AccionClinica[] ordenadas = pila.aArregloCronologico(new AccionClinica[0]);
        for (AccionClinica a : ordenadas) {
            acciones.agregar(a);
        }
        consulta.setAcciones(acciones);
        consulta.setHoraFin(LocalDateTime.now());
        consulta.setPaciente(paciente);

        // Solo medicamentos van a farmacia
        Lista<AccionClinica> itemsReceta = new Lista<>();
        for (int i = 0; i < acciones.tamanio(); i++) {
            AccionClinica a = acciones.obtener(i);
            if (a.esMedicamento()) {
                itemsReceta.agregar(a);
            }
        }

        if (itemsReceta.tamanio() > 0) {
            int folioNum = SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_RECETA);
            Receta receta = new Receta("RX-" + folioNum, paciente, itemsReceta);
            SigouamStore.colaFarmacia(getServletContext()).agregar(receta);
        }

        SigouamStore.historial(getServletContext()).push(consulta);
        SigouamStore.incrementarAtendidos(getServletContext());

        pila.vaciar();
        SigouamStore.setPacienteEnAtencion(getServletContext(), null);
        SigouamStore.setConsultaBorrador(getServletContext(), null);
    }

    private void guardarCamposClinicos(HttpServletRequest request) {
        Consulta consulta = SigouamStore.consultaBorrador(getServletContext());
        if (consulta == null) {
            Paciente p = SigouamStore.pacienteEnAtencion(getServletContext());
            if (p == null) return;
            consulta = new Consulta(
                    SigouamStore.nextId(getServletContext(), SigouamStore.SEQ_CONSULTA), p);
            SigouamStore.setConsultaBorrador(getServletContext(), consulta);
        }
        String sintomas = request.getParameter("sintomas");
        String impresion = request.getParameter("impresion");
        String antecedentes = request.getParameter("antecedentes");
        String observaciones = request.getParameter("observaciones");
        String signos = request.getParameter("signos");
        if (sintomas != null) consulta.setSintomas(sintomas.trim());
        if (impresion != null) consulta.setImpresionDiagnostica(impresion.trim());
        if (antecedentes != null) consulta.setAntecedentes(antecedentes.trim());
        if (observaciones != null) consulta.setObservaciones(observaciones.trim());
        if (signos != null) consulta.setSignosVitales(signos.trim());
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

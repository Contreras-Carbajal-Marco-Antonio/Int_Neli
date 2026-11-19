package mx.edu.utez.int_nelida;

import jakarta.servlet.ServletContext;
import mx.edu.utez.int_nelida.Adicionales.*;

/**
 * Acceso centralizado a las estructuras en memoria (ServletContext).
 */
public final class SigouamStore {

    public static final String COLA_TRIAGE = "colaTriage";
    public static final String COLA_FARMACIA = "colaFarmacia";
    public static final String PILA_HISTORIAL = "pilaHistorial";
    public static final String PILA_DESHACER = "pilaDeshacer";
    public static final String LISTA_MEDICAMENTOS = "listaMedicamentos";
    public static final String PACIENTE_ATENCION = "pacienteEnAtencion";
    public static final String CONSULTA_BORRADOR = "consultaBorrador";
    public static final String SEQ_PACIENTE = "seqPaciente";
    public static final String SEQ_MEDICAMENTO = "seqMedicamento";
    public static final String SEQ_ACCION = "seqAccion";
    public static final String SEQ_CONSULTA = "seqConsulta";
    public static final String SEQ_RECETA = "seqReceta";
    public static final String ATENDIDOS_DIA = "atendidosDia";

    private SigouamStore() {}

    public static void inicializar(ServletContext ctx) {
        if (ctx.getAttribute(COLA_TRIAGE) == null) {
            ctx.setAttribute(COLA_TRIAGE, new ColaPrioridad());
        }
        if (ctx.getAttribute(COLA_FARMACIA) == null) {
            ctx.setAttribute(COLA_FARMACIA, new Cola<Receta>());
        }
        if (ctx.getAttribute(PILA_HISTORIAL) == null) {
            ctx.setAttribute(PILA_HISTORIAL, new Pila<Consulta>());
        }
        if (ctx.getAttribute(PILA_DESHACER) == null) {
            ctx.setAttribute(PILA_DESHACER, new Pila<AccionClinica>());
        }
        if (ctx.getAttribute(LISTA_MEDICAMENTOS) == null) {
            Lista<Medicamento> meds = new Lista<>();
            meds.agregar(new Medicamento(1, "Ácido acetilsalicílico", 42, "Analgésico", "2027-06-01"));
            meds.agregar(new Medicamento(2, "Atorvastatina", 120, "Cardiovascular", "2028-01-15"));
            meds.agregar(new Medicamento(3, "Nitroglicerina", 80, "Cardiovascular", "2026-12-01"));
            meds.agregar(new Medicamento(4, "Paracetamol", 200, "Analgésico", "2027-09-20"));
            ctx.setAttribute(LISTA_MEDICAMENTOS, meds);
            ctx.setAttribute(SEQ_MEDICAMENTO, 5);
        }
        if (ctx.getAttribute(SEQ_PACIENTE) == null) ctx.setAttribute(SEQ_PACIENTE, 1);
        if (ctx.getAttribute(SEQ_ACCION) == null) ctx.setAttribute(SEQ_ACCION, 1);
        if (ctx.getAttribute(SEQ_CONSULTA) == null) ctx.setAttribute(SEQ_CONSULTA, 1);
        if (ctx.getAttribute(SEQ_RECETA) == null) ctx.setAttribute(SEQ_RECETA, 1000);
        if (ctx.getAttribute(ATENDIDOS_DIA) == null) ctx.setAttribute(ATENDIDOS_DIA, 0);
    }

    @SuppressWarnings("unchecked")
    public static ColaPrioridad colaTriage(ServletContext ctx) {
        return (ColaPrioridad) ctx.getAttribute(COLA_TRIAGE);
    }

    @SuppressWarnings("unchecked")
    public static Cola<Receta> colaFarmacia(ServletContext ctx) {
        return (Cola<Receta>) ctx.getAttribute(COLA_FARMACIA);
    }

    @SuppressWarnings("unchecked")
    public static Pila<Consulta> historial(ServletContext ctx) {
        return (Pila<Consulta>) ctx.getAttribute(PILA_HISTORIAL);
    }

    @SuppressWarnings("unchecked")
    public static Pila<AccionClinica> deshacer(ServletContext ctx) {
        return (Pila<AccionClinica>) ctx.getAttribute(PILA_DESHACER);
    }

    @SuppressWarnings("unchecked")
    public static Lista<Medicamento> medicamentos(ServletContext ctx) {
        return (Lista<Medicamento>) ctx.getAttribute(LISTA_MEDICAMENTOS);
    }

    public static Paciente pacienteEnAtencion(ServletContext ctx) {
        return (Paciente) ctx.getAttribute(PACIENTE_ATENCION);
    }

    public static void setPacienteEnAtencion(ServletContext ctx, Paciente p) {
        ctx.setAttribute(PACIENTE_ATENCION, p);
    }

    public static Consulta consultaBorrador(ServletContext ctx) {
        return (Consulta) ctx.getAttribute(CONSULTA_BORRADOR);
    }

    public static void setConsultaBorrador(ServletContext ctx, Consulta c) {
        ctx.setAttribute(CONSULTA_BORRADOR, c);
    }

    public static synchronized int nextId(ServletContext ctx, String key) {
        Integer actual = (Integer) ctx.getAttribute(key);
        if (actual == null) actual = 1;
        ctx.setAttribute(key, actual + 1);
        return actual;
    }

    public static void incrementarAtendidos(ServletContext ctx) {
        Integer n = (Integer) ctx.getAttribute(ATENDIDOS_DIA);
        if (n == null) n = 0;
        ctx.setAttribute(ATENDIDOS_DIA, n + 1);
    }

    public static int atendidosDia(ServletContext ctx) {
        Integer n = (Integer) ctx.getAttribute(ATENDIDOS_DIA);
        return n == null ? 0 : n;
    }

    public static Medicamento buscarMedicamentoPorId(ServletContext ctx, int id) {
        Lista<Medicamento> lista = medicamentos(ctx);
        for (int i = 0; i < lista.tamanio(); i++) {
            Medicamento m = lista.obtener(i);
            if (m.getId() == id) return m;
        }
        return null;
    }

    public static Medicamento buscarMedicamentoPorNombre(ServletContext ctx, String nombre) {
        if (nombre == null) return null;
        Lista<Medicamento> lista = medicamentos(ctx);
        for (int i = 0; i < lista.tamanio(); i++) {
            Medicamento m = lista.obtener(i);
            if (m.getNombre() != null && m.getNombre().equalsIgnoreCase(nombre.trim())) {
                return m;
            }
        }
        return null;
    }

    public static int indiceMedicamento(ServletContext ctx, int id) {
        Lista<Medicamento> lista = medicamentos(ctx);
        for (int i = 0; i < lista.tamanio(); i++) {
            if (lista.obtener(i).getId() == id) return i;
        }
        return -1;
    }
}

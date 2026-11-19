package mx.edu.utez.int_nelida.Adicionales;

import java.util.NoSuchElementException;

/**
 * Cola con prioridad: menor número = mayor urgencia.
 * Dentro del mismo nivel se respeta FIFO (orden de llegada).
 */
public class ColaPrioridad {
    private Nodo<Paciente> primero;
    private int tamanio;

    public ColaPrioridad() {
        primero = null;
        tamanio = 0;
    }

    public void agregar(Paciente paciente) {
        Nodo<Paciente> nuevo = new Nodo<>(paciente);
        if (primero == null
                || paciente.getPrioridad() < primero.valor.getPrioridad()) {
            nuevo.siguiente = primero;
            primero = nuevo;
        } else {
            Nodo<Paciente> actual = primero;
            while (actual.siguiente != null
                    && actual.siguiente.valor.getPrioridad() <= paciente.getPrioridad()) {
                actual = actual.siguiente;
            }
            nuevo.siguiente = actual.siguiente;
            actual.siguiente = nuevo;
        }
        tamanio++;
    }

    public Paciente atender() {
        if (estaVacia()) {
            throw new NoSuchElementException("La cola de triage está vacía");
        }
        Paciente valor = primero.valor;
        primero = primero.siguiente;
        tamanio--;
        return valor;
    }

    public Paciente consultarPrimero() {
        if (estaVacia()) {
            throw new NoSuchElementException("La cola de triage está vacía");
        }
        return primero.valor;
    }

    public Paciente buscarPorId(int id) {
        Nodo<Paciente> actual = primero;
        while (actual != null) {
            if (actual.valor.getId() == id) {
                return actual.valor;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    public boolean actualizar(Paciente actualizado) {
        if (buscarPorId(actualizado.getId()) == null) {
            return false;
        }
        // Reinsertar para respetar nueva prioridad / orden
        eliminarPorId(actualizado.getId());
        agregar(actualizado);
        return true;
    }

    public boolean eliminarPorId(int id) {
        if (primero == null) {
            return false;
        }
        if (primero.valor.getId() == id) {
            primero = primero.siguiente;
            tamanio--;
            return true;
        }
        Nodo<Paciente> actual = primero;
        while (actual.siguiente != null) {
            if (actual.siguiente.valor.getId() == id) {
                actual.siguiente = actual.siguiente.siguiente;
                tamanio--;
                return true;
            }
            actual = actual.siguiente;
        }
        return false;
    }

    public Paciente[] aArreglo() {
        Paciente[] arreglo = new Paciente[tamanio];
        Nodo<Paciente> actual = primero;
        int i = 0;
        while (actual != null) {
            arreglo[i++] = actual.valor;
            actual = actual.siguiente;
        }
        return arreglo;
    }

    public int contarPorPrioridad(int prioridad) {
        int contador = 0;
        Nodo<Paciente> actual = primero;
        while (actual != null) {
            if (actual.valor.getPrioridad() == prioridad) {
                contador++;
            }
            actual = actual.siguiente;
        }
        return contador;
    }

    public long esperaPromedioMinutos() {
        if (tamanio == 0) return 0;
        long total = 0;
        Nodo<Paciente> actual = primero;
        while (actual != null) {
            total += actual.valor.getMinutosEspera();
            actual = actual.siguiente;
        }
        return total / tamanio;
    }

    public int tamanio() {
        return tamanio;
    }

    public boolean estaVacia() {
        return primero == null;
    }
}

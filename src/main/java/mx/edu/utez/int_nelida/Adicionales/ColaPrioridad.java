package mx.edu.utez.int_nelida.Adicionales; // Paquete de estructuras de datos auxiliares

import java.util.NoSuchElementException; // Excepción para cuando se pide un elemento que no existe

/**
 * Cola con prioridad: menor número = mayor urgencia.
 * Dentro del mismo nivel se respeta FIFO (orden de llegada).
 */
public class ColaPrioridad { // Cola de pacientes ordenada por prioridad de triage
    private Nodo<Paciente> primero; // Paciente más urgente (frente de la cola)
    private int tamanio; // Cantidad de pacientes en espera

    public ColaPrioridad() { // Constructor: inicia la cola vacía
        primero = null; // Sin frente
        tamanio = 0; // Cero pacientes
    }

    public void agregar(Paciente paciente) { // Inserta un paciente en su lugar según prioridad
        Nodo<Paciente> nuevo = new Nodo<>(paciente); // Crea el nodo del paciente
        if (primero == null // Si la cola está vacía
                || paciente.getPrioridad() < primero.valor.getPrioridad()) { // o es más urgente que el primero
            nuevo.siguiente = primero; // El nuevo apunta al antiguo primero
            primero = nuevo; // El nuevo pasa al frente
        } else { // Si no va al frente
            Nodo<Paciente> actual = primero; // Empieza desde el frente
            while (actual.siguiente != null // Mientras haya siguiente
                    && actual.siguiente.valor.getPrioridad() <= paciente.getPrioridad()) { // y sea igual o más urgente (FIFO)
                actual = actual.siguiente; // Avanza al siguiente nodo
            }
            nuevo.siguiente = actual.siguiente; // El nuevo apunta a lo que seguía
            actual.siguiente = nuevo; // Se inserta el nuevo en esa posición
        }
        tamanio++; // Aumenta el contador
    }

    public Paciente atender() { // Saca y devuelve el paciente más urgente
        if (estaVacia()) { // Valida que haya pacientes
            throw new NoSuchElementException("La cola de triage está vacía"); // Error si está vacía
        }
        Paciente valor = primero.valor; // Guarda el paciente del frente
        primero = primero.siguiente; // Avanza el frente
        tamanio--; // Disminuye el contador
        return valor; // Devuelve el paciente atendido
    }

    public Paciente consultarPrimero() { // Devuelve el más urgente sin sacarlo
        if (estaVacia()) { // Valida que haya pacientes
            throw new NoSuchElementException("La cola de triage está vacía"); // Error si está vacía
        }
        return primero.valor; // Regresa el paciente del frente
    }

    public Paciente buscarPorId(int id) { // Busca un paciente por su id
        Nodo<Paciente> actual = primero; // Empieza desde el frente
        while (actual != null) { // Recorre toda la cola
            if (actual.valor.getId() == id) { // Si coincide el id
                return actual.valor; // Devuelve el paciente encontrado
            }
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return null; // No se encontró
    }

    public boolean actualizar(Paciente actualizado) { // Reemplaza los datos de un paciente existente
        if (buscarPorId(actualizado.getId()) == null) { // Si el paciente no existe
            return false; // No se pudo actualizar
        }
        // Reinsertar para respetar nueva prioridad / orden
        eliminarPorId(actualizado.getId()); // Quita la versión anterior
        agregar(actualizado); // Inserta la nueva en su posición correcta
        return true; // Actualización exitosa
    }

    public boolean eliminarPorId(int id) { // Elimina un paciente por su id
        if (primero == null) { // Si la cola está vacía
            return false; // Nada que eliminar
        }
        if (primero.valor.getId() == id) { // Si el que se elimina es el primero
            primero = primero.siguiente; // El frente avanza
            tamanio--; // Disminuye el contador
            return true; // Eliminación exitosa
        }
        Nodo<Paciente> actual = primero; // Empieza desde el frente
        while (actual.siguiente != null) { // Recorre mirando el siguiente nodo
            if (actual.siguiente.valor.getId() == id) { // Si el siguiente es el buscado
                actual.siguiente = actual.siguiente.siguiente; // Lo salta para quitarlo
                tamanio--; // Disminuye el contador
                return true; // Eliminación exitosa
            }
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return false; // No se encontró el id
    }

    public Paciente[] aArreglo() { // Copia la cola a un arreglo en orden de atención
        Paciente[] arreglo = new Paciente[tamanio]; // Arreglo del tamaño de la cola
        Nodo<Paciente> actual = primero; // Empieza desde el frente
        int i = 0; // Índice de escritura
        while (actual != null) { // Recorre todos los nodos
            arreglo[i++] = actual.valor; // Copia el paciente y avanza el índice
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return arreglo; // Devuelve el arreglo
    }

    public int contarPorPrioridad(int prioridad) { // Cuenta pacientes con cierta prioridad
        int contador = 0; // Inicia el conteo en cero
        Nodo<Paciente> actual = primero; // Empieza desde el frente
        while (actual != null) { // Recorre toda la cola
            if (actual.valor.getPrioridad() == prioridad) { // Si la prioridad coincide
                contador++; // Suma uno al conteo
            }
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return contador; // Devuelve el total
    }

    public long esperaPromedioMinutos() { // Calcula la espera promedio en minutos
        if (tamanio == 0) return 0; // Sin pacientes, el promedio es cero
        long total = 0; // Acumulador de minutos
        Nodo<Paciente> actual = primero; // Empieza desde el frente
        while (actual != null) { // Recorre toda la cola
            total += actual.valor.getMinutosEspera(); // Suma los minutos de espera de cada paciente
            actual = actual.siguiente; // Avanza al siguiente nodo
        }
        return total / tamanio; // Divide entre el número de pacientes
    }

    public int tamanio() { // Devuelve cuántos pacientes hay
        return tamanio; // Regresa el contador
    }

    public boolean estaVacia() { // Indica si no hay pacientes
        return primero == null; // Vacía si no hay frente
    }
}

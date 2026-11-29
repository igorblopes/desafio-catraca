package br.com.catraca.events.persistence;

import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Exige a transação do chamador: sem ela, um lock seria liberado ao fim da própria instrução. */
final class Transactions {

    private Transactions() {
    }

    static void requireActive(String operation) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException(operation + " exige uma transação ativa do chamador");
        }
    }
}

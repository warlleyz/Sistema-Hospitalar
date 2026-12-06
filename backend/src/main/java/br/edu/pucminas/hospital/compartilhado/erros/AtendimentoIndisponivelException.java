package br.edu.pucminas.hospital.compartilhado.erros;

public class AtendimentoIndisponivelException extends RegraNegocioException {
    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}

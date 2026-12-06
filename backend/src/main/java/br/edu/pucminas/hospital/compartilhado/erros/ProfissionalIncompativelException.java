package br.edu.pucminas.hospital.compartilhado.erros;

public class ProfissionalIncompativelException extends RegraNegocioException {
    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}

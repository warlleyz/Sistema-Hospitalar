package br.edu.pucminas.hospital.compartilhado.erros;

public class QuartoSemVagasException extends RegraNegocioException {
    public QuartoSemVagasException() { super("Quarto sem vagas disponiveis."); }
}

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package testesFW.cucumber;

import com.super_bits.modulosSB.SBCore.ConfigGeral.CarameloCode;
import com.super_bits.modulosSB.SBCore.ConfigGeral.SBCore;
import com.super_bits.modulosSB.SBCore.UtilGeral.UtilCRCOrdenacaoAlfabeto;
import com.super_bits.modulosSB.SBCore.UtilGeral.UtilCRCStringFiltros;
import com.super_bits.modulosSB.SBCore.modulos.ManipulaArquivo.UtilCRCArquivoTexto;
import com.super_bits.modulosSB.SBCore.modulos.ManipulaArquivo.UtilCRCArquivos;
import com.super_bits.modulosSB.SBCore.modulos.Mensagens.FabMensagens;
import com.super_bits.modulosSB.SBCore.modulos.comunicacao.FabTipoComunicacao;
import com.super_bits.modulosSB.SBCore.modulos.comunicacao.FabTipoRespostaComunicacao;
import com.super_bits.modulosSB.SBCore.modulos.servicosCore.ErroDetectandoTelaBloqueio;
import cucumber.api.CucumberOptions;
import cucumber.api.junit.Cucumber;
import cucumber.runtime.Runtime;
import cucumber.runtime.RuntimeGlue;
import cucumber.runtime.RuntimeOptions;
import cucumber.runtime.io.ResourceLoader;
import cucumber.runtime.junit.FeatureRunner;
import gherkin.formatter.model.Step;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.coletivojava.fw.api.tratamentoErros.FabErro;
import org.junit.rules.TestRule;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunNotifier;
import org.junit.runners.model.InitializationError;
import testesFW.ItfTestesSBCore;

/**
 *
 * @author sfurbino
 */
public class CucumberSBTestes extends Cucumber {

    private final RuntimeGlue analizadorGherkin;
    private final List<EtapaCucumber> etapasNaoEncontradas = new ArrayList();

    private final List<Step> stepsNaoInjetadas;
    private final List<Step> stepsArquivoFeature;
    private final List<EtapaCucumber> etapasImplementadasNoPacote = new ArrayList();

    public CucumberSBTestes(Class classe) throws InitializationError, IOException {
        super(classe);
        //  getChildren().

        try {
            TesteIntegracaoFuncionalidadeCucumber.CLASSE_FLUXO = classe;
            analizadorGherkin = UtilSBCucumber.getReflexaoAnalizadorGherkin(this);
            stepsNaoInjetadas = UtilSBCucumber.getReflexaoEtapasNaoInjetadas(analizadorGherkin);
            etapasImplementadasNoPacote.addAll(UtilSBCucumber.getReflexaotEtapasImplementasNoPacote(analizadorGherkin, getRunnerAnnotations()));
            stepsArquivoFeature = UtilSBCucumber.getReflexaoEtapasArquivo(this);

            // etapasNaoInjetadas.
        } catch (Throwable t) {

            throw new UnsupportedOperationException("Falha inicializando cucumber" + t.getMessage());
        }

    }

    private String validarArquivoFeature() {
        if (!getChildren().isEmpty()) {
            return null;
        }
        CucumberOptions opcoes = (CucumberOptions) getTestClass().getJavaClass().getAnnotation(CucumberOptions.class);
        String features = opcoes == null ? "nao definido" : Arrays.toString(opcoes.features());
        String tags = opcoes == null ? "nao definido" : Arrays.toString(opcoes.tags());
        return "Nenhum arquivo .feature encontrado para o fluxo " + getTestClass().getJavaClass().getSimpleName() + "."
                + "\n features: " + features
                + "\n tags:     " + tags
                + "\n Verifique se o arquivo existe em src/test/resources no caminho indicado em features"
                + " e se contem a tag indicada em tags.";
    }

    private String validarPacoteEtapas() {
        String tag = UtilSBCucumber.getTagFincionalidade(getRunnerAnnotations());
        String pacoteEsperado = "org.coletivoJava.fw.projetos." + SBCore.getGrupoProjeto()
                + ".implementacao.cucumber." + tag.toLowerCase() + ".etapas";

        CucumberOptions opcoes = (CucumberOptions) getTestClass().getJavaClass().getAnnotation(CucumberOptions.class);
        if (opcoes != null && Arrays.asList(opcoes.glue()).contains(pacoteEsperado)) {
            return null;
        }

        String caminhoPasta = SBCore.getCaminhoDesenvolvimento() + "/src/test/java/" + pacoteEsperado.replace(".", "/");
        File pasta = new File(caminhoPasta);
        String situacaoPasta;
        if (pasta.isDirectory()) {
            situacaoPasta = "A pasta do pacote ja existe: " + caminhoPasta;
        } else if (pasta.mkdirs()) {
            situacaoPasta = "Pasta do pacote criada: " + caminhoPasta;
        } else {
            situacaoPasta = "Nao foi possivel criar a pasta do pacote: " + caminhoPasta;
        }

        String glueAtual = opcoes == null ? "nenhum @CucumberOptions encontrado" : Arrays.toString(opcoes.glue());
        return "O glue do fluxo " + getTestClass().getJavaClass().getSimpleName() + " esta fora do padrao."
                + "\n Atual:    " + glueAtual
                + "\n Esperado: glue = \"" + pacoteEsperado + "\""
                + "\n " + situacaoPasta
                + "\n As classes de etapa sao geradas e numeradas neste pacote, ajuste o @CucumberOptions.";
    }

    public void numerarClasses() {
        int i = 1;
        for (Step stepFile : stepsArquivoFeature) {

            EtapaCucumber etapa = UtilSBCucumber.getEtapaInstanciadaBySepFile(etapasImplementadasNoPacote, stepFile);
            if (etapa != null) {

                String classe = etapa.getNomeClasseImplementada();

                // Obter o nome da classe (com pacote)
                String parteAnalizada = classe.substring(0, 2);
                boolean umaNomvaOrdenacao = !parteAnalizada.contains("_");

                String valorAtual = UtilCRCStringFiltros.getApenasLetras(parteAnalizada);

                String letraOrdemCorreta = UtilCRCOrdenacaoAlfabeto.numeroParaLetras(i);
                if (!valorAtual.equals(letraOrdemCorreta)) {
                    String parteNova = "";
                    if (umaNomvaOrdenacao) {
                        parteNova = letraOrdemCorreta + "_" + classe.substring(0, 2);
                    } else {
                        parteNova = parteAnalizada.replace(valorAtual, letraOrdemCorreta);
                    }
                    String novoNomeClasse = parteNova + classe.substring(2, classe.length());
                    String caminho = UtilSBCucumber.gerarCaminhoDiretorioClasseEtapa(etapa);
                    String arquivoAntigo = caminho + "/" + classe + ".java";
                    String arquivoNovo = caminho + "/" + novoNomeClasse + ".java";

                    UtilCRCArquivos.renomearArquivo(arquivoAntigo, arquivoNovo);
                    UtilCRCArquivoTexto.substituirTextoNoArquivo(arquivoNovo, classe, novoNomeClasse);

                }
            }
            i++;
        }
    }

    @Override
    public void run(RunNotifier notifier) {

        try {
            ItfTestesSBCore teste = (ItfTestesSBCore) getTestClass().getJavaClass().newInstance();
            teste.configContextoExecucao();
            String erroPacote = validarPacoteEtapas();
            if (erroPacote != null) {
                System.err.println(erroPacote);
                CarameloCode.getServicoMensagemFireForget().enviaMensagem(FabMensagens.ERRO_FATAL.getMsgDesenvolvedor(erroPacote));
                notifier.fireTestFailure(new Failure(getDescription(), new IllegalStateException(erroPacote)));
                return;
            }
            String erroFeature = validarArquivoFeature();
            if (erroFeature != null) {
                System.err.println(erroFeature);
                notifier.fireTestFailure(new Failure(getDescription(), new IllegalStateException(erroFeature)));
                return;
            }
            numerarClasses();
        } catch (InstantiationException ex) {
            Logger.getLogger(CucumberSBTestes.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            Logger.getLogger(CucumberSBTestes.class.getName()).log(Level.SEVERE, null, ex);
        }
        try {
            super.run(notifier);
        } catch (Throwable t) {
            SBCore.RelatarErro(FabErro.PARA_TUDO, "Falha catastrófica (frase em homenagem ao Delphi), "
                    + "que significa que o sistema precisa parar, um erro precisa ser corrigido", t);
        }
        List<EtapaCucumber> todasEtapas = new ArrayList();

        if (!stepsNaoInjetadas.isEmpty()) {

            String tagFuncionalidade = UtilSBCucumber.getTagFincionalidade(getRunnerAnnotations());
            final String tagFuncionalidadeSemArroba = tagFuncionalidade.replace("@", "");
            Map<String, Step> mapaEtapasDoArquivoFuncionalidadePorDescricao = new HashMap<>();
            stepsArquivoFeature.stream().forEach(etapa -> {
                EtapaCucumber novaEtapa = new EtapaCucumber(etapa, tagFuncionalidadeSemArroba);
                if (!todasEtapas.contains(novaEtapa)) {
                    todasEtapas.add(novaEtapa);
                    mapaEtapasDoArquivoFuncionalidadePorDescricao.put(etapa.getName(), etapa);
                }
            });

            System.out.println("Foram encontradas etapas sem mapeamento entre o metodo java e o arquivo Gherkin .feature");

            for (Step etapa : stepsNaoInjetadas) {
                try {
                    Step etapaOriginal = mapaEtapasDoArquivoFuncionalidadePorDescricao.getOrDefault(etapa.getName(), etapa);
                    EtapaCucumber etapaCucumber = new EtapaCucumber(etapaOriginal,
                            tagFuncionalidadeSemArroba);
                    if (!etapasNaoEncontradas.contains(etapaCucumber)) {
                        etapasNaoEncontradas.add(etapaCucumber);
                    }
                } catch (Throwable t) {
                    SBCore.RelatarErro(FabErro.SOLICITAR_REPARO, "Falha processando etapas não injetada." + t.getMessage(), t);
                }
            }

            System.out.println("O sistema irá criar a classe com Strings estáticas que definem as funcionalidades" + tagFuncionalidade);
            SBCore.getServicoComunicacao().gerarComunicacaoSistema_UsuarioLogado(FabTipoComunicacao.NOTIFICAR, tagFuncionalidade);

            UtilSBCucumber.gerarVariaveisEstaticasDasEtapas(todasEtapas, tagFuncionalidadeSemArroba);
            etapasNaoEncontradas.stream().forEach(etapa -> {
                try {
                    if (SBCore.getServicoComunicacao().aguardarRespostaComunicacao(
                            SBCore.getServicoComunicacao().getCanalPadrao().getRegistro(),
                            SBCore.getServicoComunicacao().gerarComunicacaoSistema_UsuarioLogado(FabTipoComunicacao.PERGUNTAR_SIM_OU_NAO,
                                    "A imlementação da etapa:" + etapa.getDescritivo() + " \n não foi encontrada, isso pode acontecer por uma mudança de nome, ou criação de nova etapa, você deve criar uma nova classe apenas se tiver adicionado uma nova etapa, deseja criar uma nova classe para implementar a etapa?"),
                            0, FabTipoRespostaComunicacao.SIM) == FabTipoRespostaComunicacao.SIM) {
                        UtilSBCucumber.gerarClasseImplementacaoEtapa(etapa, tagFuncionalidadeSemArroba);
                    }
                } catch (ErroDetectandoTelaBloqueio ex) {
                    CarameloCode.RelatarErro(FabErro.SOLICITAR_REPARO, "Falha detectando tela do usuário para bloqueio de processo", ex);
                }

            });

        }
    }

    @Override
    protected List<TestRule> classRules() {
        return super.classRules(); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    protected void collectInitializationErrors(List<Throwable> errors) {
        super.collectInitializationErrors(errors); //To change body of generated methods, choose Tools | Templates.

    }

    @Override
    protected Runtime createRuntime(ResourceLoader resourceLoader, ClassLoader classLoader, RuntimeOptions runtimeOptions) throws InitializationError, IOException {
        return super.createRuntime(resourceLoader, classLoader, runtimeOptions); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    protected void runChild(FeatureRunner child, RunNotifier notifier) {
        super.runChild(child, notifier); //To change body of generated methods, choose Tools | Templates.
    }

}

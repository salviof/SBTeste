/*
 *  Desenvolvido pela equipe Super-Bits.com CNPJ 20.019.971/0001-90

 */
package testesFW.geradorDeCodigo.util.model.geradorCodigo.valorLogico;

import com.super_bits.modulosSB.SBCore.ConfigGeral.FabNomeClassePadraoAtributoEntidade;
import com.super_bits.modulosSB.SBCore.ConfigGeral.FabPacoteCRCProjeto;
import com.super_bits.modulosSB.SBCore.ConfigGeral.SBCore;
import org.coletivojava.fw.api.tratamentoErros.FabErro;
import com.super_bits.modulosSB.SBCore.modulos.objetos.InfoCampos.campoInstanciado.ItfCampoInstanciado;
import com.super_bits.modulosSB.SBCore.modulos.objetos.MapaObjetosProjetoAtual;
import com.super_bits.modulosSB.SBCore.modulos.objetos.calculos.ValorLogicoCalculoGenerico;
import com.super_bits.modulosSB.SBCore.modulos.objetos.estrutura.ItfEstruturaCampoEntidade;
import com.super_bits.modulosSB.SBCore.modulos.objetos.estrutura.ItfEstruturaDeEntidade;
import testesFW.geradorDeCodigo.util.model.geradorCodigo.GeradorClassePacoteImplEntidade;
import org.jboss.forge.roaster.model.source.AnnotationSource;
import org.reflections.ReflectionUtils;
import com.super_bits.modulosSB.SBCore.ConfigGeral.FabTipoCodigoDeEntidade;
import static com.super_bits.modulosSB.SBCore.ConfigGeral.FabTipoCodigoDeEntidade.EXTENCAO_MODULO_ERP;
import com.super_bits.modulosSB.SBCore.modulos.Controller.Interfaces.calculos.ComoValorLogicoAtributoObjeto;
import com.super_bits.modulosSB.SBCore.modulos.comunicacao.FabTipoComunicacao;
import com.super_bits.modulosSB.SBCore.modulos.comunicacao.FabTipoRespostaComunicacao;
import testesFW.geradorDeCodigo.util.UtilSBDevelGeradorCodigoModel;

/**
 *
 * @author desenvolvedor
 */
public class GeradorValorLogicoEntidadeImplementacao extends GeradorClassePacoteImplEntidade {

    public static String gerarSubPacote(ItfEstruturaCampoEntidade pCampo) {
        return pCampo.getEstruturaPai().getNome();
    }

    /**
     * Para uma entidade que estende outra (ex.: ExecucaoIAPesquisaTypebot
     * estende ExecucaoIA), procura, subindo a herança, a classe de valor
     * lógico do mesmo campo na entidade pai: primeiro a extensão do projeto
     * (ValorLogicoExt...), depois a implementação padrão do módulo.
     *
     * @param pCampo campo da entidade filha
     * @return a classe a estender, ou null se nenhuma entidade pai tiver
     */
    public static Class getClasseValorLogicoDaEntidadePai(ItfEstruturaCampoEntidade pCampo) {
        try {
            Class entidade = MapaObjetosProjetoAtual.getClasseDoObjetoByNome(pCampo.getEstruturaPai().getNomeEntidade());
            Class classePai = entidade == null ? null : entidade.getSuperclass();
            while (classePai != null && !Object.class.equals(classePai)) {
                Class classeValorLogico = getClasseValorLogicoDoCampo(classePai, pCampo.getNomeDeclarado());
                if (classeValorLogico != null) {
                    return classeValorLogico;
                }
                classePai = classePai.getSuperclass();
            }
        } catch (Throwable t) {
            SBCore.RelatarErro(FabErro.SOLICITAR_REPARO, "Falha procurando o valor lógico da entidade pai de " + pCampo.getSlugIdentificador(), t);
        }
        return null;
    }

    private static Class getClasseValorLogicoDoCampo(Class pEntidadePai, String pNomeCampo) {
        ItfEstruturaDeEntidade estruturaPai;
        try {
            estruturaPai = MapaObjetosProjetoAtual.getEstruturaObjeto(pEntidadePai);
        } catch (Throwable t) {
            return null;
        }
        if (estruturaPai == null || estruturaPai.getCamposComValorLogico() == null) {
            return null;
        }
        for (ItfEstruturaCampoEntidade campoPai : estruturaPai.getCamposComValorLogico()) {
            if (!pNomeCampo.equals(campoPai.getNomeDeclarado())) {
                continue;
            }
            //extensão do projeto para o pai (ex.: ValorLogicoExtErpcaramExecucaoIASystemPromptMD)
            String nomeExtensao = UtilSBDevelGeradorCodigoModel.getNomeClasseValorLogico(campoPai);
            String pacoteExtensao = new GeradorClassePacoteImplEntidade(estruturaPai, nomeExtensao).getCodigoJava().getPackage();
            Class classe = ReflectionUtils.forName(pacoteExtensao + "." + nomeExtensao);
            if (classe != null) {
                return classe;
            }
            //implementação padrão do módulo para o pai
            String nomePadrao = FabPacoteCRCProjeto.MODULO_ERP_IMPLEMENTACAO_ESTRUTURA_ENTIDADE.getPacoteCanonicoDeEntidade(estruturaPai)
                    + "." + FabNomeClassePadraoAtributoEntidade.CLASSE_CAMPO_ENTIDADE_VALOR_LOGICO_IMPLMENTACAO_PADRAO_ERP.getNomeClassseAtributoEntidade(campoPai);
            return ReflectionUtils.forName(nomePadrao);
        }
        return null;
    }

    public GeradorValorLogicoEntidadeImplementacao(ItfEstruturaCampoEntidade pCampo) {
        super(pCampo.getEstruturaPai(),
                UtilSBDevelGeradorCodigoModel.getNomeClasseValorLogico(pCampo));
        FabTipoCodigoDeEntidade tipoCodigo = FabTipoCodigoDeEntidade.getTipoProjeto(pCampo.getEstruturaPai());
        try {

            switch (tipoCodigo) {
                case EXTENCAO_MODULO_ERP:

                    String nomeCanonico = FabPacoteCRCProjeto.MODULO_ERP_IMPLEMENTACAO_ESTRUTURA_ENTIDADE.getPacoteCanonicoDeEntidade(pCampo.getEstruturaPai());
                    nomeCanonico = nomeCanonico + "." + FabNomeClassePadraoAtributoEntidade.CLASSE_CAMPO_ENTIDADE_VALOR_LOGICO_IMPLMENTACAO_PADRAO_ERP.getNomeClassseAtributoEntidade(pCampo);
                    Class classeERP = (Class<? extends ComoValorLogicoAtributoObjeto>) ReflectionUtils.forName(nomeCanonico);
                    if (classeERP == null) {
                        //entidade criada no projeto estendendo uma entidade do módulo: estende o valor lógico do pai
                        classeERP = getClasseValorLogicoDaEntidadePai(pCampo);
                    }
                    if (classeERP == null) {
                        if (SBCore.getServicoComunicacao().aguardarRespostaComunicacao(SBCore.getServicoComunicacao().getCanalPadrao().getRegistro(),
                                SBCore.getServicoComunicacao().gerarComunicacaoSistema_UsuarioLogado(FabTipoComunicacao.PERGUNTAR_SIM_OU_NAO,
                                        "A implementação padrão "
                                        + FabNomeClassePadraoAtributoEntidade.CLASSE_CAMPO_ENTIDADE_VALOR_LOGICO_IMPLMENTACAO_PADRAO_ERP.getNomeClassseAtributoEntidade(pCampo)
                                        + " não foi encontrada, para extender, " + getCodigoJava().getName()
                                        + "\n isso pode acontecer  porque você não importou o pacote, ou porque essa é uma entidade extendida e você deve extender na mão, ou porque a entidade ainda não foi criada no módulo"
                                        + "vpcê quer importar o generico de valor logico e seguir adiante?"
                                ),
                                0, FabTipoRespostaComunicacao.PERSONALIZADA) == FabTipoRespostaComunicacao.SIM) {
                            getCodigoJava().extendSuperType(ValorLogicoCalculoGenerico.class);
                        } else {
                            throw new Throwable("Implementação do módulo não foi encontrada");
                        }
                    } else {
                        getCodigoJava().extendSuperType(classeERP);
                    }
                    break;
                case PROJETO_AUTONOMO:
                case MODULO_ERP:
                    getCodigoJava().extendSuperType(ValorLogicoCalculoGenerico.class);
                    break;
                default:
                    throw new AssertionError();
            }

            GeradorValorLogicoEntidadeAnotacao geradorAnotacao = null;
            GeradorValorLogicoEntidadeEnum geradorEnum = null;
            geradorAnotacao = new GeradorValorLogicoEntidadeAnotacao(pCampo.getEstruturaPai());
            geradorEnum = new GeradorValorLogicoEntidadeEnum(pCampo.getEstruturaPai());

            getCodigoJava().addImport(geradorAnotacao.getCodigoJava());
            getCodigoJava().addImport(geradorEnum.getCodigoJava());
            Class entidade = MapaObjetosProjetoAtual.getClasseDoObjetoByNome(pCampo.getEstruturaPai().getNomeEntidade());
            getCodigoJava().addImport(entidade);
            //getCodigoJava().addImport(SBCore.clasrefes);

            getCodigoJava().addMethod().setPublic().setConstructor(true).addParameter(ItfCampoInstanciado.class,
                    "pCampo");

            getCodigoJava().getMethods().forEach(metodo -> {
                if (metodo.isConstructor()) {
                    metodo.setBody("super(pCampo);");
                    System.out.println("Constructor");
                }
            });
            switch (tipoCodigo) {

                case EXTENCAO_MODULO_ERP:
                    getCodigoJava().addMethod("getValor(Object... pEntidade)").setReturnType(Object.class).setPublic().setBody("return super.getValor(pEntidade);").addAnnotation(Override.class);

                    break;
                case PROJETO_AUTONOMO:
                case MODULO_ERP:
                    String nomeEntidade
                            = pCampo.getEstruturaPai().getNomeEntidade();
                    getCodigoJava().addMethod("get" + nomeEntidade + "()")
                            .setPublic()
                            .setReturnType(nomeEntidade)
                            .setBody("return (" + nomeEntidade + ") getCampoInst().getObjetoRaizDoAtributo();");
                    break;
                default:
                    throw new AssertionError();
            }

            //adicionarReferenciaDeEntidade(pCampo.getEstruturaPai().getNomeEntidade());
            AnnotationSource anotacao = getCodigoJava().addAnnotation(geradorAnotacao.getCodigoJava().getName());
            anotacao.setLiteralValue("calculo", geradorEnum.getCodigoJava().getName() + "." + pCampo.getNomeDeclarado().toUpperCase());
        } catch (Throwable t) {
            SBCore.RelatarErro(FabErro.SOLICITAR_REPARO, "Erro gerando classe de validação logica" + t.getMessage(), t);
        }
        //String anotcao=geradorAnotacao.getCodigoJava();
        //getCodigoJava().addAnnotation(pCampo.getEstruturaDaEntidade(geradorAnotacao.getCodigoJava())
    }

}

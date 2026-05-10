/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.reader;

import org.jdom2.Element;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.plugin.PotentialManager;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

import java.nio.file.InvalidPathException;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Manuel Arias
 */
@FormatType(name = "PGMXReader", version = "0.5", extension = "pgmx", description = "OpenMarkov.0.5", role = "Reader")
public class PGMXReader_0_5 extends PGMXReader_0_2 implements ProbNetReader {


    // 24/10/2020 - Added Event queue behaviour property
    @Override
    protected void loadVariableAdvancedInformation( Element variableElement, ProbNet probNet, VariableType variableType,
                                                    NodeType nodeType, String variableName ) throws PGMXParserException{
        super.loadVariableAdvancedInformation(variableElement,probNet,variableType,nodeType,variableName);
        if (nodeType.equals(NodeType.EVENT)){
            try {
                Node node = probNet.getNode(variableName);
                Variable variable = node.getVariable();
                // 24/10/2020 moved from parent
                variable.setVariableType(VariableType.EVENT);
                //
                // In parent method properties is a local variable. Consider moving to a class field
                HashMap<String, String> properties = getProperties( variableElement );
                //With conditional for compatibility with models created before adding events behaviour
                if ( properties.get( XMLTags.ALWAYS_APPEND.toString() ) != null ) {
                    boolean alwaysAppend =
                            Boolean.parseBoolean( properties.get(XMLTags.ALWAYS_APPEND.toString()) );
                    node.setAlwaysAppend(alwaysAppend);
                    node.additionalProperties.remove(XMLTags.ALWAYS_APPEND.toString());

                }

            } catch (NodeNotFoundException e) {
                e.printStackTrace();
            }
        }
    }
    //






    /**
     * @param probNet
     * @param xmlPotential
     * @return <code>Potential</code>
     * @throws PGMXParserException
     */
    protected Potential getPotential(Element xmlPotential, ProbNet probNet)
            throws PGMXParserException {
        PotentialRole xmlRole = PotentialRole.CONDITIONAL_PROBABILITY;
        return getPotential(xmlPotential, probNet, xmlRole);
    }
    
    /**
     * @param probNet
     * @param eXMLPotential
     * @return <code>Potential</code>
     * @throws PGMXParserException
     */
    protected Potential getPotential(Element eXMLPotential, ProbNet probNet, PotentialRole xmlRole)
            throws PGMXParserException {
        Potential potential = null;
        // get type and role of potential
        String sXMLPotentialType = getStringXMLPotentialType(eXMLPotential);
        List<Variable> variables = getReferencedVariables(eXMLPotential, probNet);
        // Fixing Issue 383 16-08-2019
        if ( (sXMLPotentialType.equalsIgnoreCase("UnivariateDistr")) &&
            (eXMLPotential.getAttributeValue(XMLAttributes.DISTRIBUTION.toString()).equalsIgnoreCase("exact")))
        {
            Element xmlRootTable = getXMLRootTable( eXMLPotential );
            double[] table = parseDoubles( xmlRootTable.getTextNormalize() );
            TablePotential tablePotential = new TablePotential( variables, xmlRole, table );
            Element xmlRootUncertainValues = eXMLPotential.getChild( XMLTags.UNCERTAIN_VALUES.toString() );
            if ( xmlRootUncertainValues != null ) {
                tablePotential.setUncertainValues( getUncertainValues( xmlRootUncertainValues ) );
            }
            // 04/09/2019 Same problem with utility nodes and ExactDistrPotential
            if (probNet.getNode(variables.get(0)).getNodeType() == NodeType.UTILITY){
                ExactDistrPotential exactDistrPotential = new ExactDistrPotential(variables, xmlRole, table);
                return exactDistrPotential;
            }

            return tablePotential;
        }
        // End Fixing Issue 383 16-08-2019
        if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(UniformPotential.class))) {
            potential = getUniformPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(TablePotential.class))) {
            try {
                Element child = eXMLPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString());
                if (child != null) {
                List<Element> uncertainParametersList = eXMLPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString()).
                       getChildren(XMLTags.UNCERT_PARAM.toString());
                if (uncertainParametersList != null) {
                    for (Element uncertainParameter : uncertainParametersList) {
                        if ((uncertainParameter.getAttributeValue(XMLAttributes.TYPE.toString())).equals("Function")) {
                            potential = getAugmentedTablePotential(eXMLPotential, xmlRole, variables);
                            break;
                        }
                    }
                }
                }
            } catch(Exception e) {
                throw new PGMXParserException("Exception en getPotential", eXMLPotential);
            } finally {
                if (potential == null) {
                    potential = getTablePotential(eXMLPotential, probNet, xmlRole, variables);
                }
            }

        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(TreeADDPotential.class))) {
            potential = getTreeADDPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(CycleLengthShift.class))) {
            potential = getCycleLengthShiftPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(SameAsPrevious.class))) {
            potential = getSameAsPrevious(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(SumPotential.class))) {
            potential = getSumPotential(eXMLPotential, probNet, PotentialRole.CONDITIONAL_PROBABILITY, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(ProductPotential.class))) {
        	potential = getProductPotential(eXMLPotential, probNet, PotentialRole.CONDITIONAL_PROBABILITY, variables);
		} else if (sXMLPotentialType.equalsIgnoreCase("ICIModel")){
			potential = getICIPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(WeibullHazardPotential.class))) {
            potential = getWeibullPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(ExponentialHazardPotential.class))) {
            potential = getExponentialHazardPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(LinearCombinationPotential.class))
        		|| PotentialManager.getAlternativeNames(LinearCombinationPotential.class).contains(sXMLPotentialType)) {
            potential = getLinearRegressionPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(FunctionPotential.class))) {
            potential = getFunctionPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(UnivariateDistrPotential.class))) {
            potential = getUnivariateDistrPotential(eXMLPotential, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(DeltaPotential.class))) {
            potential = getDeltaPotential(eXMLPotential, probNet, xmlRole, variables); 
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(ExponentialPotential.class))) {
            potential = getExponentialPotential(eXMLPotential, probNet, xmlRole, variables); 
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(BinomialPotential.class))) {
            potential = getBinomialPotential(eXMLPotential, probNet, xmlRole, variables);     
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(ExactDistrPotential.class))) {
                potential = getExactDistrPotential(eXMLPotential, probNet, xmlRole, variables);
            // Added 08/2019 - 15/04/2020 added IncrementPotential and TreeWithEventsPotential - 24/05/2022 TimeToEventTablePotential renamed to DistributionTablePotential; 28/08/2023 ExternalPotential added
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(TransitionTablePotential.class))) {
            potential = getTransitionTablePotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(DistributionTablePotential.class))) {
            potential = getDistributionTablePotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(IncrementPotential.class))) {
            potential = getIncrementPotential(eXMLPotential, probNet, xmlRole, variables);
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(ExternalPotential.class))) {
            potential = getExternalPotential(eXMLPotential, probNet, xmlRole, variables);

        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(TreeWithEventsPotential.class))) {
            potential = getTreeWithEventsPotential(eXMLPotential, probNet, xmlRole, variables);
            //14/03/2023 - TreeWithExcludedEventsPotential (Cochlear)
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(TreeWithExcludedEventsPotential.class))) {
            potential = getTreeWithExcludedEventsPotential(eXMLPotential, probNet, xmlRole, variables);
            //18/03/2023 - IndicatorPotential (Cochlear, TSD-15 mini)
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(IndicatorPotential.class))) {
            potential = getIndicatorPotential(eXMLPotential, probNet, xmlRole, variables);
            //25/10/2023 - PiecewiseExponentialPotential
        } else if (sXMLPotentialType.equalsIgnoreCase(PotentialManager.getPotentialName(PiecewiseExponentialPotential.class))) {
            potential = getPiecewiseExponentialPotential(eXMLPotential, probNet, xmlRole, variables);
            //
        } else {
            throw new PGMXParserException("Potential type " + sXMLPotentialType + " not supported", eXMLPotential);
        }

        Element xmlComment = eXMLPotential.getChild(XMLTags.COMMENT.toString());
        if(xmlComment != null) {
            potential.setComment(xmlComment.getText());
        }
        return potential;
    }

    /**
     * @param xmlPotential
     * @return PotentialRole
     */
    protected PotentialRole getPotentialRole(Element xmlPotential) {
		String xmlPotentialRole = xmlPotential.getAttributeValue(XMLAttributes.ROLE.toString());
        PotentialRole xmlRole;
        if (xmlPotentialRole.equalsIgnoreCase("utility")) {
            xmlRole = PotentialRole.UNSPECIFIED;
        } else {
            xmlRole = PotentialRole.getEnumMember(xmlPotentialRole);
        }
		return xmlRole;
	}
    
	/**
	 * Reads an UnivariateDistrPotential from the Element xmlPotential
	 * @param xmlPotential
	 * @param xmlRole
	 * @param variables
	 * @return the UnivariateDistrPotential read
     * @throws PGMXParserException
	 */
    protected Potential getUnivariateDistrPotential(Element xmlPotential, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
    	String univariateName= xmlPotential.getAttributeValue(XMLAttributes.DISTRIBUTION.toString());
    	String parametrization =xmlPotential.getAttributeValue(XMLAttributes.PARAMETRIZATION.toString());
        Element xmlRootTable = xmlPotential.getChild(XMLTags.PARAMETERS.toString());
        double[] table = parseDoubles(xmlRootTable.getTextNormalize());     

        UnivariateDistrPotential potential; 
        try {
        	potential = new UnivariateDistrPotential(variables,univariateName,parametrization,xmlRole);
        	List<Variable> parameterVariables = potential.getParameterVariables();
             
            List<Variable> vDistributionTable= new ArrayList<Variable>(potential.getFiniteStatesVariables());
            vDistributionTable.add(0,potential.getPseudoVariableDistribution());
            potential.getAugmentedTable().setValues(table);
        	potential.setDistributionTable(getAugmentedTable(xmlPotential, xmlRole,vDistributionTable, parameterVariables));
        } catch(Exception e) {
            throw new PGMXParserException("Exception in getUnivariateDistrPotential.", xmlPotential);
        }
    	return potential;
    	
    }

    /**
     * @param xmlPotential
     * @param xmlRole
     * @param variables
     * @return Potential
     * @throws PGMXParserException
     */
    protected Potential getAugmentedTablePotential(Element xmlPotential, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
        List<Variable>  finiteStatesVariables;
        List<Variable>  parameterVariables;
        AugmentedTablePotential potential;

        try{
            potential = new AugmentedTablePotential(variables,xmlRole);
            parameterVariables = potential.getParameterVariables();
            finiteStatesVariables = potential.getFiniteStatesVariables();
        } catch(Exception e) {
            throw new PGMXParserException("Exception in getAugmentedTablePotential", xmlPotential);
        }
        potential.setAugmentedTable( getAugmentedTable(xmlPotential, xmlRole, finiteStatesVariables, parameterVariables));
        return potential;
    }

    /**
     * @param xmlPotential
     * @param xmlRole
     * @param finiteStatesVariables
     * @param parameterVariables
     * @return AugmentedTable
     */
    protected AugmentedTable getAugmentedTable(Element xmlPotential, PotentialRole xmlRole,
                                               List<Variable> finiteStatesVariables, List<Variable> parameterVariables){
        List<Element> uncertainParametersList = xmlPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString()).
                getChildren(XMLTags.UNCERT_PARAM.toString());
        String[] functionValues = new String[uncertainParametersList.size()];
        int i = 0;      
        for (Element uncertainParameter:uncertainParametersList){
            functionValues[i++]= uncertainParameter.getText();                
        } 
        return new AugmentedTable( finiteStatesVariables, xmlRole, functionValues);
    }

    //  created in 03/2019.   Impossible configurations added in 08/09/2019. Distributions 15/09/2019. getDistributionTablePotential renamed from getTimeToEventTablePotential 24/05/2022
    // 14/08/2022 impossibleConfiguration removed
    // 28/08/2023 ExternalPotential added; MontecarloOptions added

    // 28/08/2023 MontecarloOptions added
    // FIXME 28/08/2023 update after decision for MonteCarlo options; some elements hardcoded
    @Override
    protected void getInferenceOptions( Element root, ProbNet probNet ){
        super.getInferenceOptions(root, probNet);
        getMonteCarloOptions(root.getChild( XMLTags.INFERENCE_OPTIONS.toString()),probNet);

    }

    /**
     * Reads the Monte Carlo options for evaluating DESnets
     * @param inferenceOptions XML subtree with the inference options
     * @param probNet probNet being created reading the pgmx file
     */
    protected void getMonteCarloOptions( Element inferenceOptions, ProbNet probNet )
    {
        Element monteCarloOptions = inferenceOptions.getChild( XMLTags.MONTE_CARLO_OPTIONS.toString() );
        if ( monteCarloOptions == null) return;

        String childName = monteCarloOptions.getChildTextTrim(XMLTags.NUMBER_OF_SIMULATIONS.toString());
        if (!( (childName ==null)  || (childName.isEmpty())))
            probNet.getInferenceOptions().getMonteCarloOptions().setNumSimulations(Integer.parseInt(childName));

        //28/08/2023 When using getValue, when there are extra spaces, /n, or /t (possibly introduced by hand) parseInt throws an exception
        //FIXME 28/08/2023 replace getValue for getChildTextTrim
//        Element numSeries = monteCarloOptions.getChild( XMLTags.NUMBER_OF_SERIES.toString() );
//        probNet.getInferenceOptions().getMonteCarloOptions().setNumSeries(Integer.parseInt( numSeries.getValue() ));
        childName = monteCarloOptions.getChildTextTrim(XMLTags.NUMBER_OF_SERIES.toString());
        if (!( (childName ==null)  || (childName.isEmpty())))
            probNet.getInferenceOptions().getMonteCarloOptions().setNumSeries(Integer.parseInt(childName));

        childName = monteCarloOptions.getChildTextTrim(XMLTags.INPUT_DATA_FILE.toString());
        if (!( (childName ==null)  || (childName.isEmpty())))
            try {
                probNet.getInferenceOptions().getMonteCarloOptions().setInputFilePath(Paths.get(childName));
            }catch(InvalidPathException e){
                //If the file is not valid do nothing
            }
    }


        /**
         * Reads an EventTablePotential from the Element xmlPotential
         * @param xmlPotential
         * @param xmlRole
         * @param variables
         * @return the EventTablePotential read
         * @throws PGMXParserException
         */
        protected Potential getTransitionTablePotential
        (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            Element xmlRootTable = getXMLRootTable( xmlPotential );
            double[] table = parseDoubles( xmlRootTable.getTextNormalize() );
            TransitionTablePotential potential;
            try {
                potential = new TransitionTablePotential(variables,xmlRole);
                potential.getTablePotential().setValues(table);
                //14/08/2022 impossibleConfiguration removed
    //            addImpossibleConfigurations(xmlPotential, probNet, potential);
            } catch(Exception e) {
                throw new PGMXParserException("Exception in .", xmlPotential);
            }
            return potential;

        }

        /**
         * Reads an EventTablePotential from the Element xmlPotential
         * @param xmlPotential
         * @param xmlRole
         * @param variables
         * @return the EventTablePotential read
         * @throws PGMXParserException
         */
        protected Potential getDistributionTablePotential
        (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            Element distribution = xmlPotential.getChild(XMLTags.VALUE.toString());
            String distributionName = distribution.getAttributeValue(XMLAttributes.DISTRIBUTION.toString());
            //08/10/2020 -parametrization added
            String distributionParametrization = distribution.getAttributeValue(XMLAttributes.PARAMETRIZATION.toString());


            Element xmlRootTable = getXMLRootTable( xmlPotential );
            Element xmlUncertain =  xmlPotential.getChild(XMLTags.UNCERTAIN_VALUES.toString());

            double[] table = parseDoubles( xmlRootTable.getTextNormalize() );
            DistributionTablePotential potential;
            try {
                potential = new DistributionTablePotential(variables,xmlRole,distributionName, distributionParametrization);
                potential.getTableWithEvents().setValues(table);
                // 20/05/2024 Begin PSA
                UncertainValue[] uncertainValues;
                if (xmlUncertain != null) {
                    uncertainValues = getUncertainValues(xmlUncertain);
                    potential.getTableWithEvents().setUncertainValues(uncertainValues);
                }
                // End PSA
                // 15/12/2019 added functionValues to tableWithEvents
                if (potential.hasFunctionValues()){
                    addFunctionValues(xmlPotential, potential);

                }
                //14/08/2022 impossibleConfiguration removed
    //            addImpossibleConfigurations(xmlPotential, probNet,  potential);
            } catch(Exception e) {
                throw new PGMXParserException("Exception in .", xmlPotential);
            }
            return potential;

        }

        /**
         * 15/12/2019
         * Added function values to TimeToEventTable
         * @param xmlPotential
         * @param potential
         */
        private void addFunctionValues(Element xmlPotential, DistributionTablePotential potential){

            Element eFunctionValues = xmlPotential.getChild("FunctionValues");
            List<Element> eFunctionValuesList = eFunctionValues.getChildren();
            List<String> sFunctionValues = new ArrayList<>();
            for (Element eFunctionValue:eFunctionValuesList){
                sFunctionValues.add(eFunctionValue.getText());
            }
            potential.getTableWithEvents().getTableWithFunctions().setFunctionValues(sFunctionValues.stream().toArray(String[]::new));
        }

        //14/08/2022 impossibleConfiguration removed
    //    /**
    //     * Reads impossible configurations from potentials implementing the ImpossibleConfiguration interface
    //     * TODO change configurations for being used by all potentials with ImpossibleConfigurations
    //     * TODO create the strings variables
    //     * @param xmlPotential
    //     * @param probNet
    //     * @param potentialWithImpossibleConfigurations
    //     */
    //    private void addImpossibleConfigurations(Element xmlPotential, ProbNet probNet, ImpossibleConfiguration potentialWithImpossibleConfigurations) {
    //        List<Configuration> impossibleConfigurations = potentialWithImpossibleConfigurations.getImpossibleConfigurations();
    //        Element eICs = xmlPotential.getChild("ImpossibleConfigurations");
    //
    //        if (eICs != null) {
    //            List<Element> iCElements = eICs.getChildren();
    //            for (Element iC : iCElements) {
    //                List<Element> eFindings = iC.getChildren();
    //                List<Finding> configuration = new ArrayList<Finding>();
    //                for (Element eFinding : eFindings) {
    //                    String variableName = eFinding.getAttribute("variable").getValue();
    //                    String stateName = eFinding.getAttribute("state").getValue();
    //                    Variable variable = null;
    //                    State state = null;
    //                    try {
    //                        //TODO Change; think about configurations/EvidenceCases and make it independant from potential
    //                        if (variableName.compareTo("Events") ==0){
    //                            List<Variable> variables=null;
    //                            if (potentialWithImpossibleConfigurations instanceof TransitionTablePotential) {
    //                               variables = ((TransitionTablePotential) potentialWithImpossibleConfigurations).getTablePotential().getVariables();
    //                          } else if   (potentialWithImpossibleConfigurations instanceof DistributionTablePotential){
    //                               variables = ((DistributionTablePotential) potentialWithImpossibleConfigurations).getTableWithEvents().getTablePotential().getVariables();
    //                          }
    //                          variable = variables.stream().filter(v -> v.getName().equals("Events"))
    //                                  .findAny()
    //                                  .orElse(null);
    //                        } else
    //                            variable = probNet.getVariable(variableName);
    //                             state = variable.getState(stateName);
    ////                    } catch (NodeNotFoundException e) {
    ////                        e.printStackTrace();
    ////                    } catch (InvalidStateException e) {
    ////                        e.printStackTrace();
    //                    } catch (Exception e){
    //                        e.printStackTrace();
    //                    }
    //
    //                    configuration.add(new Finding(variable, state));
    //                }
    //                impossibleConfigurations.add(new Configuration(configuration));
    //            }
    //        }
    //    }


        protected Potential getIncrementPotential
                (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            IncrementPotential potential;
            try {
                potential = new IncrementPotential(variables,xmlRole);
            } catch(Exception e) {
                throw new PGMXParserException("Exception in .", xmlPotential);
            }
            return potential;

        }


        protected Potential getTreeWithEventsPotential
                (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            Element xmlRootTable = getXMLRootTable( xmlPotential );

            TreeWithEventsPotential potential=null;
            try {
                potential = new TreeWithEventsPotential(variables,xmlRole);
                List<Variable> noEventVariables = variables.subList(1, variables.size()).stream().filter(variable -> variable.getVariableType()!=VariableType.EVENT ).collect(Collectors.toList());
                int i=1;
                while (xmlPotential.getChildren().size() >1) {
                    // Each TreeADD is encoded by two elements: Top Variable and Branches
                    // It is coded this way to use getTreeADDBranches instead of repeating code. FIXME merge
                    //Top Variable + branches
                    Element xmlTopVariable = xmlPotential.getChild(XMLTags.TOP_VARIABLE.toString() );
                    Variable topVariable = getVariable(xmlTopVariable, probNet);
                    xmlPotential.removeContent(1);
                    List<Variable> branchVariables = new ArrayList<>();
                    branchVariables.add(variables.get(0));
                    branchVariables.add(topVariable);
                    branchVariables.addAll(noEventVariables);
                    List<TreeADDBranch> branches = getTreeADDBranches(xmlPotential, probNet, topVariable, xmlRole, branchVariables);
                    xmlPotential.removeContent(1);
                    TreeADDPotential treeADDPotential = new TreeADDPotential(branchVariables, topVariable, xmlRole, branches);
                    potential.setTree(topVariable, treeADDPotential);

                }
            } catch(Exception e) {
    //            throw new PGMXParserException("Exception in .", xmlPotential);
                e.printStackTrace();
            }
            return potential;

        }



        //14/03/2023 - Tree potential in events where events does not take part in computing the TTE FIXME Check
        protected Potential getTreeWithExcludedEventsPotential
                (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            Element xmlRootTable = getXMLRootTable( xmlPotential );

            TreeWithExcludedEventsPotential potential=null;
            try {
                potential = new TreeWithExcludedEventsPotential(variables,xmlRole);
                List<Variable> noEventVariables = variables.subList(1, variables.size()).stream().filter(variable -> variable.getVariableType()!=VariableType.EVENT ).collect(Collectors.toList());
                //TreeADD; only one child
                // Each TreeADD is encoded by two elements: Top Variable and Branches
                // It is coded this way to use getTreeADDBranches instead of repeating code. FIXME merge
                //Top Variable + branches
                Element xmlTopVariable = xmlPotential.getChild(XMLTags.TOP_VARIABLE.toString() );
                Variable topVariable = getVariable(xmlTopVariable, probNet);
                xmlPotential.removeContent(1);
                List<Variable> branchVariables = new ArrayList<>();
                branchVariables.add(variables.get(0));
                branchVariables.add(topVariable);
                branchVariables.addAll(noEventVariables);
                List<TreeADDBranch> branches = getTreeADDBranches(xmlPotential, probNet, topVariable, xmlRole, branchVariables);
                   xmlPotential.removeContent(1);
                TreeADDPotential treeADDPotential = new TreeADDPotential(branchVariables, topVariable, xmlRole, branches);
                potential.setNoEventTree(treeADDPotential);

            } catch(Exception e) {
    //            throw new PGMXParserException("Exception in .", xmlPotential);
                e.printStackTrace();
            }
            return potential;

        }
        //18/03/2023
        /**
         * @param xmlPotential
         * @param probNet
         * @param role
         * @param variables
         * @return
         * @throws PGMXParserException
         */
        protected Potential getIndicatorPotential( Element xmlPotential, ProbNet probNet, PotentialRole role,
                                               List<Variable> variables )
                throws PGMXParserException
        {
            Element xmlTte = xmlPotential.getChild( XMLTags.TTE.toString() );
            Element xmlPOcurrence = xmlPotential.getChild( XMLTags.P_OCCURRENCE.toString());
            IndicatorPotential indicatorPotential = new IndicatorPotential(variables,role, Double.parseDouble(xmlTte.getText()), Double.parseDouble(xmlPOcurrence.getText()));
            return indicatorPotential;
        }

        //28/08/2023 ExternalPotential added
        protected Potential getExternalPotential
        (Element xmlPotential, ProbNet probNet, PotentialRole xmlRole, List<Variable> variables) throws PGMXParserException {
            ExternalPotential potential;
            try {
                potential = new ExternalPotential(variables,xmlRole);
            } catch(Exception e) {
                throw new PGMXParserException("Exception in .", xmlPotential);
            }
            return potential;

        }

        // 25/10/2023
        protected Potential getPiecewiseExponentialPotential(Element xmlPotential, ProbNet probNet, PotentialRole xmlRole,
                                                             List<Variable> variables ) throws PGMXParserException
        {
            PiecewiseExponentialPotential potential;
            try {
                FunctionPotential initTimeFunction = (FunctionPotential)getFunctionPotential(xmlPotential,probNet,xmlRole,variables);

                String lifeTableIntervalsStr= xmlPotential.getChildText(XMLTags.SLICES.toString());
                String[] numbersString = lifeTableIntervalsStr.split("\\s+");
                double[] lifeTableIntervals = Arrays.stream(numbersString).mapToDouble(Double::parseDouble).toArray();
                String lifeTableProbString= xmlPotential.getChildText(XMLTags.VALUES.toString());
                numbersString = lifeTableProbString.split("\\s+");
                double[] lifeTableProb = Arrays.stream(numbersString).mapToDouble(Double::parseDouble).toArray();
                TreeMap<Double, Double> lifeTableValues = new TreeMap<>();
                for (int i = 0; i < lifeTableIntervals.length; i++) {
                    lifeTableValues.put(lifeTableIntervals[i],lifeTableProb[i]);
                }
                boolean useRates= Boolean.parseBoolean(xmlPotential.getChildText(XMLTags.RATES.toString()));
                potential = new PiecewiseExponentialPotential(variables,xmlRole,lifeTableValues,initTimeFunction, useRates);
            } catch(Exception e) {
                throw new PGMXParserException("Exception in .", xmlPotential);
            }
            return potential;
        }
        //
}	
	
	
	
	
 
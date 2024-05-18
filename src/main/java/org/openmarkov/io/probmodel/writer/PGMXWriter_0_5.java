/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.jdom2.Element;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithEventsPotential;
import org.openmarkov.core.model.network.potential.treeadd.TreeWithExcludedEventsPotential;
import org.openmarkov.core.model.network.type.DESNetworkType;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

import java.util.Arrays;
import java.util.List;

/**
 * @author Manuel Arias
 * @version 0.2
 */
@FormatType(name = "PGMXWriter0_2",  version = "0.5", extension = "pgmx", description = "OpenMarkov.0.5", role = "Writer")
public class PGMXWriter_0_5 extends PGMXWriter_0_2 implements ProbNetWriter {

	// Methods
	/**
	 * @param netName = path + network name + extension
	 * @param probNet
	 */
	public void writeProbNet(String netName, ProbNet probNet) throws WriterException {
		formatVersionNumber= "0.5.0";
		super.writeProbNet(netName, probNet);
	}

	/**
	 * @param netName = path + network name + extension
	 * @param probNet
	 * @param evidences list of evidence cases
	 */
	public void writeProbNet(String netName, ProbNet probNet, List<EvidenceCase> evidences) throws WriterException {
		formatVersionNumber= "0.5.0";
		super.writeProbNet(netName, probNet, evidences);
	}
    
	/**
	 * @param probNet
	 * @param root
	 */
	protected void writePolicies(ProbNet probNet, Element root) {
		Element policiesElement = new Element(XMLTags.POLICIES.toString());
		boolean existsAtLeastOnePolicy = false;
		List<Variable> decisionVariables = probNet.getVariables(NodeType.DECISION);
		for (Variable variable : decisionVariables) {
			Node node = probNet.getNode(variable);
			if (node.hasPolicy()) {
				existsAtLeastOnePolicy = true;
				List<Potential> decisionPotentials = node.getPotentials();
				for (Potential decisionPotential : decisionPotentials) {
					Element potentialElement = new Element(XMLTags.POTENTIAL.toString());
					getPotential(probNet, decisionPotential, potentialElement);
					policiesElement.addContent(potentialElement);
				}
			}
		}
		if (existsAtLeastOnePolicy) {
			root.addContent(policiesElement);
		}
	}

	/**
	 * Writes the link restriction
	 * 
	 * @param link
	 * @param linkElement
	 */
	protected void getLinkRestriction(Link<Node> link, Element linkElement) {
		double[] table = ((TablePotential) link.getRestrictionsPotential()).values;

		boolean hasRestriction = false;
		for (int i = 0; i < table.length; i++) {
			if (table[i] == 0.0) {
				hasRestriction = true;
			}
		}
		if (hasRestriction) {
			Potential potential = link.getRestrictionsPotential();
			Element restrictionPotential = new Element(XMLTags.POTENTIAL.toString());
			String potentialType = potential.getClass().getAnnotation(PotentialType.class).name();
			restrictionPotential.setAttribute(XMLAttributes.TYPE.toString(), potentialType);
			Element variables = new Element(XMLTags.VARIABLES.toString());
			Element variable1 = new Element(XMLTags.VARIABLE.toString());
			variable1.setAttribute(XMLAttributes.NAME.toString(), potential.getVariable(0).getName());
			Element variable2 = new Element(XMLTags.VARIABLE.toString());
			variable2.setAttribute(XMLAttributes.NAME.toString(), potential.getVariable(1).getName());
			variables.addContent(variable1);
			variables.addContent(variable2);
			Element valuesElement = new Element(XMLTags.VALUES.toString())
					.setText(getValuesInAString(((TablePotential) link.getRestrictionsPotential()).values));
			restrictionPotential.addContent(variables);
			restrictionPotential.addContent(valuesElement);
			linkElement.addContent(restrictionPotential);
		}
	}

	/**
	 * @param probNet
	 * @param probNetElement
	 * @param potentialsElement
	 */
	protected void getPotentials(ProbNet probNet, Element probNetElement, Element potentialsElement) {
		// HashMap of declared TablePotentials
		List<Potential> potentials = probNet.getPotentials();
		for (Potential potential : potentials) {
			Variable potentialVariable = potential.getVariable(0);
			// Do not write here policies
			if ((probNet.getNode(potentialVariable).getNodeType() != NodeType.DECISION)
					&& (potential.getPotentialRole() != PotentialRole.POLICY)) {
				Element potentialElement = new Element(XMLTags.POTENTIAL.toString());
				getPotential(probNet, potential, potentialElement);
				potentialsElement.addContent(potentialElement);
			}
		}
		probNetElement.addContent(potentialsElement);
	}

	/**
	 * @param potential
	 * @param potentialElement
	 * @param potentialElement
	 */
	protected void getPotential(ProbNet probNet, Potential potential, Element potentialElement) {
		getPotentialAttributesAndVariables(potential, potentialElement);
		getPotentialBody(probNet, potential, potentialElement);
	}

	/**
	 *
	 * @param potential
	 * @param potentialElement
	 */
	protected void getPotentialAttributesAndVariables(Potential potential, Element potentialElement) {
		TablePotential tablePotential = null;
		/*
		 * if (potential instanceof ExactDistrPotential) { ExactDistrPotential
		 * exactDistrPotential = (ExactDistrPotential) potential; tablePotential =
		 * exactDistrPotential.getTablePotential(); } Potential wrapped = tablePotential
		 * == null ? potential : tablePotential;
		 */
		Potential wrapped = potential;

		String potentialType = wrapped.getClass().getAnnotation(PotentialType.class).name();
		if (potentialType.equals("AugmentedTable")){
			potentialType = "Table";
		}

		// This is a patch. TODO modify XML files to add Strings and other improvements
		if (wrapped.getClass() == TablePotential.class || wrapped.getClass() == ExactDistrPotential.class) {
			potentialType = "UnivariateDistr";
			String distribution = "exact";
			potentialElement.setAttribute(XMLAttributes.TYPE.toString(), potentialType);
			potentialElement.setAttribute(XMLAttributes.DISTRIBUTION.toString(), distribution);
		} else {
			potentialElement.setAttribute(XMLAttributes.TYPE.toString(), potentialType);
		}

		// TODO add function attribute

		getPotentialComment(wrapped, potentialElement);

		// TODO add aditionalProperties child

		getPotentialVariables(potential, potentialElement);
	}

	/**
	 *
	 * @param potential
	 * @param potentialElement
	 */
	protected void getPotentialVariables(Potential potential, Element potentialElement) {
		List<Variable> potentialVariables = potential.getVariables();
		if (!potentialVariables.isEmpty()) {
			writePotentialVariables(potentialVariables, potentialElement);
		}
	}

	/**
	 *
	 * @param probNet
	 * @param potential
	 * @param potentialElement
	 */
	protected void getPotentialBody(ProbNet probNet, Potential potential, Element potentialElement) {
		super.getPotentialBody(probNet, potential, potentialElement);
		if (potential instanceof UnivariateDistrPotential) { // New from the previous version of the writer
			getUnivariateDistrPotential(potentialElement, (UnivariateDistrPotential) potential);
		} else if (potential instanceof AugmentedTablePotential) { // New from the previous version of the writer
			getAugmentedTablePotential(potentialElement, ((AugmentedTablePotential) potential).getAugmentedTable());
		}
		//CMI encapsulated in 16/12/2019 - 15/04/2020 added IncrementPotential and Tree With Events Ptential
		if (potential instanceof DistributionTablePotential){
			getDistributionTablePotential(potential, potentialElement);
		}
		if (potential instanceof TransitionTablePotential)   {
			getTransitionTablePotential(potential, potentialElement);
		}

		if (potential instanceof TreeWithEventsPotential)   {
			getTreeWithEventsPotential( probNet, potential, potentialElement);
		}
		//14/03/2023 TreeWithExcludedEvents
		if (potential instanceof TreeWithExcludedEventsPotential)   {
			getTreeWithExcludedEventsPotential( probNet, potential, potentialElement);
		}

		//18/03/2023 IndicatorPotential
		if (potential instanceof IndicatorPotential)   {
			getIndicatorPotential( probNet, potential, potentialElement);
		}

		//25/10/2023
		if (potential instanceof PiecewiseExponentialPotential){
			getPiecewiseExponentialPotential( probNet, potential, potentialElement);
		}

		//CMF

	}


	// CMI 16/12/2019 - 24/05/2022 DistributionTablePotential renamed from TimeToEventTablePotential - 14/08/2022 impossibleConfiguration removed

	/**
	 * This method writes a DistributionTablePotential in the .pgmx
	 * @param potential
	 * @param potentialElement
	 */
	private void getTransitionTablePotential(Potential potential, Element potentialElement){
		getValuesTablePotential(((TransitionTablePotential) potential).getTablePotential(), potentialElement);
		//14/08/2022 impossibleConfiguration removed
//		if (	((TransitionTablePotential) potential).hasImpossibleConfiguration()){
//			writeImpossibleConfiguration(((TransitionTablePotential) potential).getImpossibleConfigurations(), potentialElement);
//		}

	}

	/**
	 * This method writes a TransitionTablePotential in the .pgmx
	 * @param potential
	 * @param potentialElement
	 */
	private void getDistributionTablePotential(Potential potential, Element potentialElement) {
		DistributionTablePotential distributionTablePotential = (DistributionTablePotential)potential;
		Element dElement = new Element(XMLTags.VALUE.toString());
		dElement.setAttribute(XMLAttributes.DISTRIBUTION.toString(), distributionTablePotential.getDistributionName());
		//08/10/2020
		dElement.setAttribute(XMLAttributes.PARAMETRIZATION.toString(), distributionTablePotential.getParametrizationName());
		potentialElement.addContent(dElement);
		getValuesTablePotential(distributionTablePotential.getTableWithEvents().getTablePotential(), potentialElement);

		//15/12/2019 Added Function Values to DistributionTablePotential (24/05/2022 renamed from TimeToEventTablePotential), TODO check if these functions will be extended to every TableWithEvents
		if (distributionTablePotential.hasFunctionValues()){
			writeTableWithFunctions(distributionTablePotential, potentialElement);
		}
		//14/08/2022 impossibleConfiguration removed
//		if (	((DistributionTablePotential) potential).hasImpossibleConfiguration()){
//			writeImpossibleConfiguration(((DistributionTablePotential) potential).getImpossibleConfigurations(), potentialElement);
//		}

	}
	//CMF
	// CMI 09/2019
//	/**
//	 * TODO Look at Evidence Case and add
//	 * Write impossible configurations for Potentials implementing the ImpossibleConfiguration interface
//	 * @param impossibleConfigurations
//	 */
//	private void writeImpossibleConfiguration(ArrayList<Configuration> impossibleConfigurations,Element potentialElement) {
//		Element icElements = new Element("ImpossibleConfigurations");
//		for (Configuration iConfiguration:impossibleConfigurations){
//			Element icElement = new Element("ImpossibleConfiguration");
//			for (Finding finding: iConfiguration.getFindings()){
//				Element findingElement = new Element(XMLTags.FINDING.toString());
//				findingElement.setAttribute("variable", finding.getVariable().getName());
//				if (finding.getVariable().getVariableType() == VariableType.FINITE_STATES) {
//					findingElement.setAttribute("state", finding.getState());
//					} else {
//						findingElement.setAttribute("numericValue", new Double(finding.getNumericalValue()).toString());
//					}
//
//				icElement.addContent(findingElement);
//			}
//			icElements.addContent(icElement);
//		}
//		potentialElement.addContent(icElements);
//	}
    //CMF

  //CMI 15/12/2019

	/**
	 * Writes the function values of a DistributionTablePotential
	 * @param distributionTablePotential
	 */
	private void   writeTableWithFunctions(DistributionTablePotential distributionTablePotential, Element potentialElement){
		//TODO move "FunctionValues"
		Element functionValuesElement = new Element("FunctionValues");

		String[] functionValues = distributionTablePotential.getTableWithEvents().getTableWithFunctions().getFunctionValues();
		for (int i = 0; i < functionValues.length ; i++) {
			functionValuesElement.addContent(getFunctionElement(functionValues[i])) ;
		}
		potentialElement.addContent(functionValuesElement);
	}

	//CMF



	//CMI 15/04/2020


	private void getTreeWithEventsPotential(ProbNet probNet, Potential potential, Element potentialElement) {
		TreeWithEventsPotential treeWithEventsPotential = (TreeWithEventsPotential) potential;
		List<Variable> events =treeWithEventsPotential.getEvents();

		for (Variable event:events){
//			writeVariableName(event, dElement);
			try {
				getTreeAddPotential(treeWithEventsPotential.getTree(event), potentialElement, probNet);
			} catch (IncompatibleEvidenceException e) {
				e.printStackTrace();
			}
		}


	}

	//CMF
	//CMI 14/03/2023
	private void getTreeWithExcludedEventsPotential(ProbNet probNet, Potential potential, Element potentialElement) {
		TreeWithExcludedEventsPotential treeWithExcludedEventsPotential = (TreeWithExcludedEventsPotential) potential;
		List<Variable> events =treeWithExcludedEventsPotential.getEvents();
		getTreeAddPotential(treeWithExcludedEventsPotential.getNoEventTree(), potentialElement, probNet);

	}
	//CMF

	//CMI 18/03/2023
	private void getIndicatorPotential(ProbNet probNet, Potential potential, Element potentialElement) {
		IndicatorPotential indicatorPotential = (IndicatorPotential) potential;
		Element tteElement = new Element(XMLTags.TTE.toString());
		tteElement.setText(String.valueOf(indicatorPotential.getTte()));
		potentialElement.addContent(tteElement);
		Element pOccurrenceElement = new Element(XMLTags.P_OCCURRENCE.toString());
		pOccurrenceElement.setText(String.valueOf(indicatorPotential.getpOccurrence()));
		potentialElement.addContent(pOccurrenceElement);
	}

	//CMF

	//CMI 25/10/2023
	private void getPiecewiseExponentialPotential(ProbNet probNet, Potential potential, Element potentialElement) {
		PiecewiseExponentialPotential piecewiseExponentialPotential = (PiecewiseExponentialPotential) potential;
		Element initValueFunctionElement = getFunctionElement( piecewiseExponentialPotential.getInitTimeFunction().getFunction());
		potentialElement.addContent(initValueFunctionElement);
		Element useRatesElement = new Element(XMLTags.RATES.toString());
		useRatesElement.setText(String.valueOf(piecewiseExponentialPotential.isUseRates()));
		potentialElement.addContent(useRatesElement);
		Element lifeTableValuesElement = new Element(XMLTags.SLICES.toString());
		lifeTableValuesElement.addContent(Arrays.toString(piecewiseExponentialPotential.getPiecewiseTable().keySet().toArray(new Double[0])).replaceAll("[\\[\\],]" , ""));
		potentialElement.addContent(lifeTableValuesElement);
		Element lifeTableProbElement = new Element(XMLTags.VALUES.toString());
		lifeTableProbElement.addContent(Arrays.toString(piecewiseExponentialPotential.getPiecewiseTable().values().toArray(new Double[0])).replaceAll("[\\[\\],]" , ""));
		potentialElement.addContent(lifeTableProbElement);
	}
	// CMF

	//CMI 28/08/2023 writing Monte Carlo options for DES
	/**
	 * Writes Inference Options in the PGMX
	 *
	 * FIXME to be merged with super class when DESnets are integrated
	 *
	 * @param probNet
	 * @param root
	 */
	@Override
	protected void writeInferenceOptions(ProbNet probNet, Element root) {
		Element inferenceOptionsElement = new Element(XMLTags.INFERENCE_OPTIONS.toString());

		if (probNet.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType() != null) {
			getMulticriteriaOptions(probNet, inferenceOptionsElement);
		}

		if (!probNet.hasConstraint(OnlyAtemporalVariables.class)) {
			getTemporalOptions(probNet, inferenceOptionsElement);
		}
		// Added; the rest is the same code in the parent class
		if (probNet.getNetworkType() instanceof DESNetworkType)		{
			getMonteCarloOptions(probNet, inferenceOptionsElement);
		}
		//
		root.addContent(inferenceOptionsElement);

	}

	/**
	 * Writes Monte Carlo Options for DESnets in the PGMX
	 * @param probNet
	 * @param inferenceOptionsElement
	 */
	protected void getMonteCarloOptions(ProbNet probNet, Element inferenceOptionsElement) {
		Element monteCarloOptions = new Element(XMLTags.MONTE_CARLO_OPTIONS.toString());

		Element numSimulations = new Element(XMLTags.NUMBER_OF_SIMULATIONS.toString());
		numSimulations.addContent(String.valueOf(probNet.getInferenceOptions().getMonteCarloOptions().getNumSimulations()));
		monteCarloOptions.addContent(numSimulations);

		Element numSeries = new Element(XMLTags.NUMBER_OF_SERIES.toString());
		numSeries.addContent(String.valueOf(probNet.getInferenceOptions().getMonteCarloOptions().getNumSeries()));
		monteCarloOptions.addContent(numSeries);

		if (probNet.getInferenceOptions().getMonteCarloOptions().getInputFilePath()!=null){
			Element inputFile = new Element(XMLTags.INPUT_DATA_FILE.toString());
			inputFile.addContent(probNet.getInferenceOptions().getMonteCarloOptions().getInputFilePath().toString());
			monteCarloOptions.addContent(inputFile);
		}
		inferenceOptionsElement.addContent(monteCarloOptions);
	}


	//CMI 25/10/2020 - Method overridden to add property to events in DESNets


	/**
	 * @param variableElement
	 * @param additionalElement
	 * @param node
	 */
	@Override
	protected void getAdditionalProperties(Element variableElement, Element additionalElement, Node node) {
		super.getAdditionalProperties(variableElement, additionalElement, node);
		if ((node.getNodeType() == NodeType.EVENT)){
			if (additionalElement.getParent() ==null) variableElement.addContent(additionalElement);
			Element propertyElement = new Element(XMLTags.PROPERTY.toString());
			propertyElement.setAttribute(XMLAttributes.NAME.toString(), XMLTags.ALWAYS_APPEND.toString());
			propertyElement.setAttribute(XMLAttributes.VALUE.toString(), Boolean.toString(node.isAlwaysAppend()));
			additionalElement.addContent(propertyElement);
		}
	}

	//CMF

	/**
	 * Adds an UnivariateDistrPotential to the XML structure
	 * @param xmlElement 
	 * @param potential
	 */
	protected void getUnivariateDistrPotential(Element xmlElement, UnivariateDistrPotential potential){
		xmlElement.setAttribute(XMLAttributes.DISTRIBUTION.toString(), potential.getProbDensFunctionUnivariateName());
		xmlElement.setAttribute(XMLAttributes.PARAMETRIZATION.toString(), potential.getProbDensFunctionParametrizationName());
		Element parametersElement = new Element(XMLTags.PARAMETERS.toString());
		parametersElement.setText(getValuesInAString(potential.getDistributionTable().getValues()));
		getAugmentedTablePotential(xmlElement, potential.getAugmentedTable());
		// Write table values to the XML file
		xmlElement.addContent(parametersElement);		
	}

	/**
	 *
	 * @param xmlElement
	 * @param augmentedTable
	 */
	protected void getAugmentedTablePotential(Element xmlElement, AugmentedTable augmentedTable){
        Element parametersElement = new Element(XMLTags.UNCERTAIN_VALUES.toString());
        
        String[] functionValues = augmentedTable.getFunctionValues();
        for (String function:functionValues){
            Element uncertParamElement = new Element(XMLTags.UNCERT_PARAM.toString());
            uncertParamElement.setAttribute( XMLAttributes.TYPE.toString(), XMLTags.FUNCTION.toString());
            uncertParamElement.addContent( function );
            parametersElement.addContent( uncertParamElement);
        }
        // Write table values to the XML file
        xmlElement.addContent(parametersElement);       
    }

}
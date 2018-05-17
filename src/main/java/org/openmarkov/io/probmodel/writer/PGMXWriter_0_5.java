/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

import java.util.List;

import org.jdom2.Element;
import org.jdom2.CDATA;

/**
 * @author mkpalacio
 * @author marias
 * @version 0.6
 */
@FormatType(name = "PGMXWriter0_2",  version = "0.5", extension = "pgmx", description = "OpenMarkov.0.5", role = "Writer")
public class PGMXWriter_0_5 extends PGMXWriter implements ProbNetWriter {

	// Methods
	/**
	 * @param netName
	 *            = path + network name + extension. <code>String</code>
	 * @param probNet
	 *            . <code>ProbNet</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet) throws WriterException {
		formatVersionNumber= "0.5.0";
		super.writeProbNet(netName, probNet);
	}

	/**
	 * @param netName
	 *            = path + network name + extension.
	 * @param probNet
	 *            . <code>ProbNet</code> <code>String</code>
	 * @param evidences
	 *            list of evidence cases. <code>ArrayList</code> of
	 *            <code>EvidenceCase</code>
	 */
	public void writeProbNet(String netName, ProbNet probNet, List<EvidenceCase> evidences) throws WriterException {
		formatVersionNumber= "0.5.0";
		super.writeProbNet(netName, probNet, evidences);
	}
    
	/**
	 * @param probNet
	 *            . <code>ProbNet</code>
	 * @param root
	 *            . <code>Element</code>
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
	 */
	protected void getPotential(ProbNet probNet, Potential potential, Element potentialElement) {

		if (potential instanceof ExactDistrPotential) {
			ExactDistrPotential exactDistrPotential = (ExactDistrPotential) potential;
			potential = exactDistrPotential.getTablePotential();
		}

		String potentialType = potential.getClass().getAnnotation(PotentialType.class).name();
		if (potentialType.equals("AugmentedTable")){
		    potentialType = "Table";
		}
		potentialElement.setAttribute(XMLAttributes.TYPE.toString(), potentialType);

		// TODO add function attribute

		getPotentialComment(potential, potentialElement);

		// TODO add aditionalProperties child

		List<Variable> potentialVariables = potential.getVariables();
		if (!potentialVariables.isEmpty()) {
			writePotentialVariables(potentialVariables, potentialElement);
		}

		Element valuesElement = null;
		if (potential instanceof TablePotential) {
			getValuesTablePotential((TablePotential)potential, potentialElement);
		} else if (potential instanceof TreeADDPotential) {
			getTreeAddPotential((TreeADDPotential)potential, potentialElement, probNet);
		} else if (potential instanceof ICIPotential) {
			getICIPotential((ICIPotential)potential, potentialElement);
		} else if (potential instanceof FunctionPotential) {
			potentialElement.addContent(getFunctionElement(((FunctionPotential) potential).getFunction()));
		} else if (potential instanceof GLMPotential) { // Another type of GLMPotential, distinct from FunctionPotential
			if (potential instanceof WeibullHazardPotential) {
				if (potential instanceof ExponentialHazardPotential) {
					getLogHazardPotential(potentialElement, (ExponentialHazardPotential) potential);
				} else {
					getWeibullHazardPotential((WeibullHazardPotential) potential, potentialElement);
				}
			}
			getGLMPotential(potentialElement, (GLMPotential) potential);
		} else if (potential instanceof DeltaPotential) {
			getDeltaPotential(potentialElement, potential);
		} else if (potential instanceof BinomialPotential) {
			getBinomialPotential(potentialElement, potential);
		} else if (potential instanceof UnivariateDistrPotential) { // New from the previous version of the writer
			getUnivariateDistrPotential(potentialElement, (UnivariateDistrPotential) potential);
		} else if (potential instanceof AugmentedTablePotential) { // New from the previous version of the writer
			getAugmentedTablePotential(potentialElement, ((AugmentedTablePotential) potential).getAugmentedTable());
		}
	}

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
		
	//CMF
		
}
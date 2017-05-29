/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel.writer;

import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.AugmentedTable;
import org.openmarkov.core.model.network.potential.AugmentedTablePotential;
import org.openmarkov.core.model.network.potential.BinomialPotential;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.ExactDistrPotential;
import org.openmarkov.core.model.network.potential.ExponentialHazardPotential;
import org.openmarkov.core.model.network.potential.ExponentialPotential;
import org.openmarkov.core.model.network.potential.FunctionPotential;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UnivariateDistrPotential;
import org.openmarkov.core.model.network.potential.WeibullHazardPotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialType;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

import java.util.List;

import org.jdom2.Element;
import org.jdom2.CDATA;

//import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
//import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;

/**
 * @author mkpalacio
 * @author marias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter",  version = "0.5", extension = "pgmx", description = "OpenMarkov.0.5", role = "Writer")
public class PGMXWriter_0_5 extends PGMXWriter implements ProbNetWriter {

	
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
					.setText(getString(((TablePotential) link.getRestrictionsPotential()).values));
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
		//CMI
		if (potentialType.equals("AugmentedTable")){
		    potentialType = "Table";
		}
		//CMF
		potentialElement.setAttribute(XMLAttributes.TYPE.toString(), potentialType);

		// TODO add function attribute

		// add comment child
		if (potential.getComment() != null && !potential.getComment().isEmpty()) {
			Element commentElement = new Element(XMLTags.COMMENT.toString());
			CDATA cdata = new CDATA(potential.getComment());
			potentialElement.addContent(commentElement.setContent(cdata));
		}

		// TODO add aditionalProperties child

		List<Variable> potentialVariables = potential.getVariables();
		if (!potentialVariables.isEmpty()) {
			writePotentialVariables(potentialVariables, potentialElement);
		}

		Element valuesElement = null;
		if (potential instanceof TablePotential) {
			valuesElement = new Element(XMLTags.VALUES.toString());
			valuesElement.setText(getString(((TablePotential) potential).values));
			// Write table values to the XML file
			potentialElement.addContent(valuesElement);
			if (((TablePotential) potential).getUncertainValues() != null) {
				Element uncertainValuesElement = getUncertainValuesElement(potential);
				potentialElement.addContent(uncertainValuesElement);
			}
		} else if (potential instanceof TreeADDPotential) {
			TreeADDPotential treePotential = (TreeADDPotential) potential;
			// Get the root node of the TreeADD
			Variable topVariable = treePotential.getRootVariable();
			// union of intervals must cover the whole range of the
			// numeric variable
			// Write the variable of the root node as the top variable of
			// the potential
			Element topVarElement = new Element(XMLTags.TOP_VARIABLE.toString());
			writeVariableName(topVariable, topVarElement);
			potentialElement.addContent(topVarElement);
			// Branches of the topVariable
			Element branchesElement = new Element(XMLTags.BRANCHES.toString());
			for (TreeADDBranch branch : treePotential.getBranches()) {
				// Recursive writing of every branch in the treeADD structure
				branchesElement.addContent(getTreeADDBranch(branch, topVariable, probNet));
			}
			// Write var names of the table potential to the XML file
			potentialElement.addContent(branchesElement);
		} else if (potential instanceof ICIPotential) {
			potentialElement.setAttribute(XMLAttributes.TYPE.toString(), "ICIModel");
			ICIPotential iciPotential = (ICIPotential) potential;
			// Model Element
			Element modelElement = new Element(XMLTags.MODEL.toString());
			modelElement.setText(iciPotential.getClass().getAnnotation(PotentialType.class).name());
			potentialElement.addContent(modelElement);
			// Subpotentials element
			Element subpotentialsElement = new Element(XMLTags.SUBPOTENTIALS.toString());
			Variable conditionedVariable = iciPotential.getVariables().get(0);
			// Noisy parameters
			for (int i = 1; i < iciPotential.getNumVariables(); ++i) {
				Variable parentVariable = iciPotential.getVariables().get(i);
				Element potentialChildElement = new Element(XMLTags.POTENTIAL.toString());
				potentialChildElement.setAttribute("type", "Table");
				Element variablesElement = new Element(XMLTags.VARIABLES.toString());
				Element conditionedVariableElement = new Element(XMLTags.VARIABLE.toString());
				conditionedVariableElement.setAttribute("name", conditionedVariable.getName());
				Element parentVariableElement = new Element(XMLTags.VARIABLE.toString());
				parentVariableElement.setAttribute("name", parentVariable.getName());
				variablesElement.addContent(conditionedVariableElement);
				variablesElement.addContent(parentVariableElement);
				Element parameterValuesElement = new Element(XMLTags.VALUES.toString());
				parameterValuesElement.setText(getString(iciPotential.getNoisyParameters(parentVariable)));
				potentialChildElement.addContent(variablesElement);
				potentialChildElement.addContent(parameterValuesElement);
				subpotentialsElement.addContent(potentialChildElement);
			}
			// Leaky parameters
			Element potentialChildElement = new Element(XMLTags.POTENTIAL.toString());
			potentialChildElement.setAttribute("type", "Table");
			Element variablesElement = new Element(XMLTags.VARIABLES.toString());
			Element conditionedVariableElement = new Element(XMLTags.VARIABLE.toString());
			conditionedVariableElement.setAttribute("name", conditionedVariable.getName());
			variablesElement.addContent(conditionedVariableElement);
			Element parameterValuesElement = new Element(XMLTags.VALUES.toString());
			parameterValuesElement.setText(getString(iciPotential.getLeakyParameters()));
			potentialChildElement.addContent(variablesElement);
			potentialChildElement.addContent(parameterValuesElement);
			subpotentialsElement.addContent(potentialChildElement);
			potentialElement.addContent(subpotentialsElement);
		} else if (potential instanceof WeibullHazardPotential) {
			WeibullHazardPotential weibullPotential = (WeibullHazardPotential) potential;
			Variable timeVariable = weibullPotential.getTimeVariable();
			if (timeVariable != null) {
				Element timeVariableElement = new Element(XMLTags.TIME_VARIABLE.toString());
				timeVariableElement.setAttribute(XMLAttributes.NAME.toString(), timeVariable.getBaseName() + "");
				timeVariableElement.setAttribute(XMLAttributes.TIMESLICE.toString(), timeVariable.getTimeSlice() + "");
				potentialElement.addContent(timeVariableElement);
			}
			if (!weibullPotential.isLog()) {
				Element logElement = new Element(XMLTags.LOG.toString());
				logElement.addContent("" + weibullPotential.isLog());
				potentialElement.addContent(logElement);
			}
			getGLMPotential(potentialElement, weibullPotential);
		} else if (potential instanceof ExponentialHazardPotential) {
			ExponentialHazardPotential exponentialHazardPotential = (ExponentialHazardPotential) potential;
			if (!exponentialHazardPotential.isLog()) {
				Element logElement = new Element(XMLTags.LOG.toString());
				logElement.addContent("" + exponentialHazardPotential.isLog());
				potentialElement.addContent(logElement);
			}
			getGLMPotential(potentialElement, exponentialHazardPotential);
		} else if (potential instanceof LinearCombinationPotential) {
			LinearCombinationPotential linearRegressionPotential = (LinearCombinationPotential) potential;
			getGLMPotential(potentialElement, linearRegressionPotential);
			//CMI Function
		} else if (potential instanceof FunctionPotential) {
			FunctionPotential functionPotential = (FunctionPotential) potential;
			getFunctionPotential(potentialElement, functionPotential);
			//CMF
			//CMI
			//For Univariate
		} else if (potential instanceof UnivariateDistrPotential) {
			UnivariateDistrPotential univariateDistrPotential = (UnivariateDistrPotential) potential;
			getUnivariateDistrPotential(potentialElement, univariateDistrPotential);
		} else if (potential instanceof AugmentedTablePotential) {
            AugmentedTablePotential AugmentedTablePotential = (AugmentedTablePotential) potential;
            getAugmentedTablePotential(potentialElement, AugmentedTablePotential.getAugmentedTable());	
			//CMF
		} else if (potential instanceof ExponentialPotential) {
			ExponentialPotential exponentialPotential = (ExponentialPotential) potential;
			getGLMPotential(potentialElement, exponentialPotential);
		} else if (potential instanceof DeltaPotential) {
			DeltaPotential deltaPotential = (DeltaPotential) potential;
			if (deltaPotential.getConditionedVariable().getVariableType() == VariableType.NUMERIC) {
				Element numericValueElement = new Element(XMLTags.NUMERIC_VALUE.toString());
				numericValueElement.setText(String.valueOf(deltaPotential.getNumericValue()));
				potentialElement.addContent(numericValueElement);
			} else {
				Element stateElement = new Element(XMLTags.STATE.toString());
				stateElement.setText(deltaPotential.getState().getName());
				potentialElement.addContent(stateElement);
			}
		} else if (potential instanceof BinomialPotential) {
			BinomialPotential binomialPotential = (BinomialPotential) potential;
			Element NumberOfCasesElement = new Element(XMLTags.NUMBER_OF_CASES.toString());
			NumberOfCasesElement.setText(String.valueOf(binomialPotential.getN()));
			potentialElement.addContent(NumberOfCasesElement);
			Element thetaElement = new Element(XMLTags.THETA.toString());
			thetaElement.setText(String.valueOf(binomialPotential.gettheta()));
			potentialElement.addContent(thetaElement);
		}

	}

	//CMI
	//For Univariate
	/**
	 * Adds an UnivariateDistrPotential to the XML structure
	 * @param xmlElement 
	 *         - Element containing the potential
	 * @param potential
	 * 		   - UnivariateDistrPotential to be added
	 */
	protected void getUnivariateDistrPotential(Element xmlElement, UnivariateDistrPotential potential){
		xmlElement.setAttribute(XMLAttributes.DISTRIBUTION.toString(), potential.getProbDensFunctionUnivariateName());
		xmlElement.setAttribute(XMLAttributes.PARAMETRIZATION.toString(), potential.getProbDensFunctionParametrizationName());
		Element parametersElement = new Element(XMLTags.PARAMETERS.toString());
		parametersElement.setText(getString(potential.getDistributionTable().getValues()));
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
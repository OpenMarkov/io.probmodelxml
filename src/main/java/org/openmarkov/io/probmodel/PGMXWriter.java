/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.jdom.Attribute;
import org.jdom.CDATA;
import org.jdom.Document;
import org.jdom.Element;
import org.jdom.output.Format;
import org.jdom.output.XMLOutputter;
import org.openmarkov.core.exception.NoFindingException;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.AdditionalProperties;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.PartitionedInterval;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.StringWithProperties;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.modelUncertainty.UncertainValue;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.PotentialType;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SameAsPrevious;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.canonical.MinPotential;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.model.network.potential.plugin.RelationPotentialType;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeManager;
import org.openmarkov.core.oopn.Instance;
import org.openmarkov.core.oopn.InstanceReferenceLink;
import org.openmarkov.core.oopn.NodeReferenceLink;
import org.openmarkov.core.oopn.OOPNet;
import org.openmarkov.core.oopn.ReferenceLink;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;

/**
 * @author mkpalacio
 * @author marias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter", extension = "pgmx", description="OpenMarkov", role = "Writer")
public class PGMXWriter implements ProbNetWriter {

	// Attributes
	/** The version format */
	protected static String FORMAT_VERSION_NUMBER = "0.2.0";

	/** @param netName = path + network name + extension. <code>String</code>
	 * @param probNet. <code>ProbNet</code> */
	public void writeProbNet(String netName, ProbNet probNet)
			throws WriterException {
		writeProbNet(netName, probNet, null);
	}

	/** @param netName = path + network name + extension.
	 * @param probNet. <code>ProbNet</code> <code>String</code>
	 * @param evidences list of evidence cases. <code>ArrayList</code> of <code>EvidenceCase</code> */
	public void writeProbNet(String netName, ProbNet probNet,
			ArrayList<EvidenceCase> evidences) throws WriterException {
		if (probNet != null) {
			// PrintWriter out = new PrintWriter(new FileOutputStream(netName));
			Element root = new Element("ProbModelXML");
			root.setAttribute(XMLAttributes.FORMAT_VERSION.toString(),
					FORMAT_VERSION_NUMBER.toString());
			try {
				writeXMLProbNet(probNet, root);
				writeEvidence(probNet, evidences, root);
				writePolicies(probNet, root);
				Document document = new Document(root);
				XMLOutputter xmlOutputter = new XMLOutputter(
						Format.getPrettyFormat());
				FileOutputStream out;
				try {
					out = new FileOutputStream(netName);
				} catch (FileNotFoundException e) {
					throw new WriterException("Can not create: " + netName
							+ " file.");
				}
				try {
					xmlOutputter.output(document, out);
					out.flush();
					out.close();
				} catch (IOException e) {
					throw new WriterException(
							"General Input/Output error writing: " + netName
									+ ".");
				}
			} catch (Exception e) {
				e.printStackTrace();
				throw new WriterException(e.getMessage());
			}
		}
	}

    /**
     * Removes from <code>evidence</code> the variables that are no longer
     * present in <code>probNet</code>
     * @param probNet. <code>ProbNet</code>
     * @param evidence. <code>EvidenceCase</code>
     */
    private void removeMissingVariablesFromEvidence (ProbNet probNet,
                                                     ArrayList<EvidenceCase> evidence)
    {
        HashSet<Variable> probNetVariables = new HashSet<Variable> (probNet.getVariables ());
        for (EvidenceCase evidenceCase : evidence)
        {
            List<Variable> evidenceVariables = evidenceCase.getVariables ();
            for (Variable variable : evidenceVariables)
            {
                if (!probNetVariables.contains (variable))
                {
                    try
                    {
                        evidenceCase.removeFinding (variable.getName ());
                    }
                    catch (NoFindingException e)
                    {
                        // Unreachable code
                    }
                }
            }
        }
    }

	/** @param probNet. <code>ProbNet</code>
	 * @param root. <code>Element</code>
	 * @throws Exception. <code>Exception</code> */
	protected void writeXMLProbNet(ProbNet probNet, Element root) {
		Element probNetElement = new Element("ProbNet");
		probNetElement.setAttribute(XMLAttributes.TYPE.toString(),
				getXMLNetworkType(probNet));
		getProbNetChildren(probNet, probNetElement);
		root.addContent(probNetElement);
	}

	/** Writes evidence nodes into XML format 
	 * @param evidence. <code>ArrayList</code> of <code>EvidenceCase</code>
	 * @param root. <code>Element</code> */
	protected void writeEvidence(ProbNet probNet, ArrayList<EvidenceCase> evidence, Element root) {
		if (evidence != null && !evidence.isEmpty()) {
		    removeMissingVariablesFromEvidence(probNet, evidence);		    
			Element evidenceElement = new Element(XMLTags.EVIDENCE.toString());
			for (EvidenceCase evidenceCase : evidence) {
				Element evidenceCaseElement = new Element(
						XMLTags.EVIDENCE_CASE.toString());
				for (Finding finding : evidenceCase.getFindings()) {
					Element findingElement = new Element(
							XMLTags.EVIDENCE_CASE.toString());
					findingElement.setAttribute("variable", finding.getVariable()
							.getName());
					if (finding.getVariable().getVariableType() == VariableType.DISCRETIZED
							|| finding.getVariable().getVariableType() == VariableType.FINITE_STATES) {
						findingElement.setAttribute("state", finding.getState());
					} else {
						findingElement.setAttribute("numericValue", new Double(
								finding.getNumericalValue()).toString());
					}
					evidenceCaseElement.addContent(findingElement);
				}
				evidenceElement.addContent(evidenceCaseElement);

			}
			root.addContent(evidenceElement);
		}
	}
	
	/** @param probNet. <code>ProbNet</code>
	 * @param root. <code>Element</code> */
	protected void writePolicies(ProbNet probNet, Element root) {
		Element policiesElement = new Element(XMLTags.POLICIES.toString());
		boolean existsAtLeastOnePolicy = false;
		List<Variable> decisionVariables = probNet.getVariables(NodeType.DECISION);
		for (Variable variable : decisionVariables) {
			ProbNode probNode = probNet.getProbNode(variable);
			if (probNode.hasPolicy()) {
				existsAtLeastOnePolicy = true;
				ArrayList<Potential> decisionPotentials = probNode.getPotentials();
				for (Potential decisionPotential : decisionPotentials) {
					getPotential(probNet, decisionPotential, 
							policiesElement, new Element(XMLTags.POTENTIAL.toString()), null);
				}
			}
		}
		if (existsAtLeastOnePolicy) {
			root.addContent(policiesElement);
		}
	}

	/** @param probNet. <code>ProbNet</code>
	 * @param probNetElement. <code>Element</code> 
	 * @throws Exception */
	protected void getProbNetChildren(ProbNet probNet, Element probNetElement) {
		getAdditionalConstraints(probNet, probNetElement, new Element(
				XMLTags.ADDITIONAL_CONSTRAINTS.toString()));
		getProbNetComment(probNet, probNetElement,
				new Element(XMLTags.COMMENT.toString()));
		getLanguage(probNet, probNetElement,
				new Element(XMLTags.LANGUAGE.toString()));
		getVariables(probNet, probNetElement,
				new Element(XMLTags.VARIABLES.toString()));
		getLinks(probNet, probNetElement, new Element(XMLTags.LINKS.toString()));
		getPotentials(probNet, probNetElement,
				new Element(XMLTags.POTENTIALS.toString()));
		getAgents(probNet, probNetElement, 
				new Element(XMLTags.AGENTS.toString()));
		getDecisionCriteria(probNet, probNetElement, 
				new Element(XMLTags.DECISION_CRITERIA.toString()));
        getAdditionalProperties(probNet, probNetElement, 
                            new Element(XMLTags.ADDITIONAL_PROPERTIES.toString()));
        // OOPN start
        if(probNet instanceof OOPNet)getOOPN((OOPNet)probNet, probNetElement, new Element(XMLTags.OOPN.toString()));
        // OOPN end		
	}
	
	/** @param probNet. <code>ProbNet</code>
     * @param probNetElement. <code>Element</code>
     * @param additionalPropertiesElement. <code>AdditionalProperties</code> */
    protected void getAdditionalProperties(ProbNet probNet, Element probNetElement,
                                            Element additionalPropertiesElement) {
        for(String propertyName : probNet.additionalProperties.keySet ()) {
            if(probNet.additionalProperties.get(propertyName) != null)
            {
                Element propertyElement = new Element(XMLTags.PROPERTY.toString());
                propertyElement.setAttribute(XMLAttributes.NAME.toString(), propertyName);
                propertyElement.setAttribute(XMLAttributes.VALUE.toString(), probNet.additionalProperties.get(propertyName).toString());
                additionalPropertiesElement.addContent(propertyElement);
            }
        }
        probNetElement.addContent(additionalPropertiesElement);
    }	

    /** @param probNet. <code>ProbNet</code>
	 * @param probNetElement. <code>Element</code>
	 * @param agentsElement. <code>Element</code> */
	protected void getAgents(ProbNet probNet, Element probNetElement, Element agentsElement) {
		ArrayList<StringWithProperties> agents = probNet.getAgents();
		if (agents != null && !agents.isEmpty()) {
			for (int i = 0; i < agents.size(); i++) {
				getAgent(agentsElement, new Element(XMLTags.AGENT.toString()), 
						agents.get(i).getString(), agents.get(i).getAdditionalProperties());
			}
			
		/*	for (String agentName : agents.getString()) {
				getAgent(agentsElement,	new Element(XMLTags.AGENT.toString()), 
						agentName, agents.getProperties(agentName));
			}*/
			probNetElement.addContent(agentsElement);
		}
	}

	/** @param agentsElement. <code>Element</code>
	 * @param agentElement. <code>Element</code>
	 * @param agentName. <code>String</code>
	 * @param properties. <code>AdditionalProperties</code> */
	protected void getAgent(Element agentsElement, Element agentElement, String agentName, 
			AdditionalProperties properties) {
		agentElement.setAttribute(XMLAttributes.NAME.toString(), agentName);
		if (properties != null && properties.size() > 0) {
			Element additionalPropertiesElement = getAdditionalPropertiesElement(properties);
			agentElement.addContent(additionalPropertiesElement);
		}
	}

	/** @param probNet. <code>ProbNet</code>
	 * @param probNetElement. <code>Element</code>
	 * @param decisionCriteriaElement. <code>Element</code> */
	protected void getDecisionCriteria(ProbNet probNet, Element probNetElement,
			Element decisionCriteriaElement) {
		ArrayList<StringWithProperties> decisionCritera = probNet.getDecisionCriteria();
		if (decisionCritera != null && !decisionCritera.isEmpty()) {
			
		//	for (String criterionName : decisionCritera.getNames()) {
			for (int i = 0; i < decisionCritera.size(); i++) {
				//getCriteria(decisionCriteriaElement, new Element(XMLTags.CRITERION.toString()), 
						//criterionName, decisionCritera.getProperties(criterionName));
						
				getCriteria(decisionCriteriaElement, new Element(XMLTags.CRITERION.toString()), 
								decisionCritera.get(i).getString(), decisionCritera.get(i).getAdditionalProperties());
				
			}
			probNetElement.addContent(decisionCriteriaElement);
		}
	}

	/** @param decisionCriteriaElement. <code>Element</code>
	 * @param criterionElement. <code>Element</code>
	 * @param criterionName. <code>String</code>
	 * @param properties. <code>AdditionalProperties</code> */
	protected void getCriteria(Element decisionCriteriaElement, Element criterionElement,
			String criterionName, AdditionalProperties properties) {
		criterionElement.setAttribute(XMLAttributes.NAME.toString(), criterionName);
		if (properties != null && properties.size() > 0) {
			Element additionalPropertiesElement = getAdditionalPropertiesElement(properties);
			criterionElement.addContent(additionalPropertiesElement);
		}
		decisionCriteriaElement.addContent(criterionElement);
	}

	/**
	 * @param properties. <code>AdditionalProperties</code>
	 * @return. <code>Element</code>
	 */
	protected Element getAdditionalPropertiesElement(AdditionalProperties properties) {
		Element additionalPropertiesElement = new Element(XMLTags.ADDITIONAL_PROPERTIES.toString());
		for(String propertyName : properties.getKeySet()) {
			Element propertyElement = new Element(XMLTags.PROPERTY.toString());
			propertyElement.setAttribute(XMLAttributes.NAME.toString(), propertyName);
			propertyElement.setAttribute(XMLAttributes.VALUE.toString(), properties.get(propertyName).toString());
			additionalPropertiesElement.addContent(propertyElement);
		}
		return additionalPropertiesElement;
	}

	/**
	 * @param probNet. <code>ProbNet</code>
	 * @param probNetElement. <code>Element</code>
	 * @param constraintsElement. <code>Element</code>
	 */
	protected void getAdditionalConstraints(
			ProbNet probNet, Element probNetElement, Element constraintsElement) {
		ArrayList<PNConstraint> constraints = probNet
				.getAdditionalConstraints();
		NetworkType networkType = probNet.getNetworkType();
		if (constraints.size() > 1) {
			for (int i = 1; i < constraints.size(); i++) {
				// TODO To implement the getArguments method in constraints
				/*
				 * if (constraints.get(i).getArguments() != null){ close =
				 * false; }
				 */
				PNConstraint constraint = constraints.get(i);
				if (!networkType.isApplicableConstraint(constraint)) {
					constraintsElement.addContent(new Element(
							XMLTags.CONSTRAINT.toString()).setAttribute(
							XMLAttributes.NAME.toString(),
							constraint.toString()));
				}
				// To be extended here when the arguments of the restrictions
				// are available
				// TODO Eliminar XMLBasicConstraints y XMLCompoundConstraints
				// TODO revisar que el toString de cada constraint sea correcto
			}
			probNetElement.addContent(constraintsElement);
		}
	}

	protected void getProbNetComment(ProbNet probNet, Element probNetElement,
			Element commentElement) {
		if (!probNet.getComment().isEmpty()) {
			CDATA cdata = new CDATA(probNet.getComment());
			/*
			 * probNetElement.addContent( commentElement.setText( probNet.
			 * getComment() ) );
			 */
			probNetElement.addContent(commentElement.addContent(cdata));
		}
	}

	/**
	 * @param probNet
	 * @param probNetElement
	 * @param languageElement
	 */
	protected void getLanguage(ProbNet probNet, Element probNetElement,
			Element languageElement) {
		if (probNet.additionalProperties.get(XMLTags.LANGUAGE.toString()) != null)
			probNetElement.addContent(languageElement
					.setText(probNet.additionalProperties.get(
							XMLTags.LANGUAGE.toString()).toString()));
	}

	/**
	 * @param probNet
	 * @param probNetElement
	 * @param variablesElement
	 */
	protected void getVariables(ProbNet probNet, Element probNetElement,
			Element variablesElement) {
		if (probNet.getNumNodes() > 0) {
			for (ProbNode probNode : probNet.getProbNodes()) {
				getVariable(variablesElement,
						new Element(XMLTags.VARIABLE.toString()), probNode);
			}
			probNetElement.addContent(variablesElement);
		}
	}

	/**
	 * @param variablesElement
	 * @param variableElement
	 * @param probNode
	 */
	protected void getVariable(Element variablesElement, Element variableElement,
			ProbNode probNode) {
		String baseName = probNode.getVariable().getBaseName();
		if (probNode.getVariable().getTimeSlice() >= 0) {
			variableElement.setAttribute(XMLAttributes.TIMESLICE.toString(),
					String.valueOf(probNode.getVariable().getTimeSlice()));
		}
		variableElement.setAttribute(XMLAttributes.NAME.toString(), baseName);
		variableElement.setAttribute(XMLAttributes.TYPE.toString(), probNode
				.getVariable().getVariableType().toString());
		variableElement.setAttribute(XMLAttributes.ROLE.toString(), probNode
				.getNodeType().toString());
		// OOPN start
		variableElement.setAttribute(XMLAttributes.IS_INPUT.toString(), new Boolean(probNode
				.isInput()).toString());
		// OOPN end
		getVariableChildren(variableElement, probNode);
		variablesElement.addContent(variableElement);
	}

	/**
	 * @param variableElement
	 * @param probNode
	 */
	protected void getVariableChildren(Element variableElement, ProbNode probNode) {
		getCommment(variableElement, probNode);
		// TODO verificar que las coordenadas sean validas no null
		getCoordinates(variableElement, probNode);
		getAdditionalProperties(variableElement, new Element(
				XMLTags.ADDITIONAL_PROPERTIES.toString()), probNode);
		// TODO verificar que el valor de unit no sea null
		if (probNode.additionalProperties.get(XMLTags.UNIT.toString()) != null)
			variableElement.addContent(new Element(XMLTags.UNIT.toString())
					.setText(String.valueOf(probNode.additionalProperties
							.get(XMLTags.UNIT.toString()))));
		getAlwaysObservedAttribute(variableElement, probNode);
		variableElement
				.addContent(new Element(XMLTags.PRECISION.toString())
						.setText(String.valueOf(probNode.getVariable()
								.getPrecision())));
		NodeType nodeType = probNode.getNodeType();
		if (nodeType == NodeType.UTILITY) {
			getDecisionCriteria(variableElement, new Element(
					XMLTags.DECISION_CRITERIA.toString()), probNode);
		}
		// states reading
		switch (probNode.getVariable().getVariableType()) {
		case NUMERIC: 
		case DISCRETIZED:
			if (probNode.getNodeType().compareTo(NodeType.UTILITY) != 0)
				getThresholds(variableElement,
						new Element(XMLTags.THRESHOLDS.toString()), probNode
						.getVariable().getPartitionedInterval());
		case FINITE_STATES:
			getStates(variableElement, new Element(XMLTags.STATES.toString()),
					probNode);
		}
	}

	protected void getThresholds(Element variableElement,
			Element thresholdsElement, PartitionedInterval partitionedInterval) {
		if (partitionedInterval.getLimits().length > 0) {
			int i = 0;
			for (double limit : partitionedInterval.getLimits()) {
				Element thresholdElement = new Element(
						XMLTags.THRESHOLD.toString());
				thresholdElement.setAttribute(XMLAttributes.VALUE.toString(),
						String.valueOf(limit));
				thresholdElement.setAttribute(
						XMLAttributes.BELONGS_TO.toString(),
						partitionedInterval.getBelongsTo(i));
				thresholdsElement.addContent(thresholdElement);
				i++;
			}
			variableElement.addContent(thresholdsElement);
		}
	}

	protected void getStates(Element variableElement, Element statesElement,
			ProbNode probNode) {
		// TODO revisar el caso para variables numéricas
		for (State singleState : probNode.getVariable().getStates()) {
			statesElement.addContent(new Element(XMLTags.STATE.toString())
					.setAttribute(XMLAttributes.NAME.toString(),
							singleState.getName()));
		}
		variableElement.addContent(statesElement);
	}
	
	protected void getDecisionCriteria(Element variableElement,
			Element decisionCriteria, ProbNode probNode) {
		if (probNode.getVariable().getDecisionCriteria() != null) {
			decisionCriteria.setAttribute(XMLAttributes.NAME.toString(),probNode.getVariable().getDecisionCriteria().getString());
			if (probNode.getVariable().getDecisionCriteria().getAdditionalProperties() != null && 
					probNode.getVariable().getDecisionCriteria().getAdditionalProperties().size() > 0) {
				Element additionalProperties = new Element(XMLTags.ADDITIONAL_PROPERTIES.toString());
				decisionCriteria.addContent(additionalProperties);
			}
			variableElement.addContent(decisionCriteria);
		}
	}

	protected void getAdditionalProperties(Element variableElement,
			Element additionalElement, ProbNode probNode) {
		if (!probNode.getPurpose().isEmpty()) {
			Element propertyElement = new Element(XMLTags.PROPERTY.toString());
			propertyElement.setAttribute(XMLAttributes.NAME.toString(),
					XMLTags.PURPOSE.toString());
			propertyElement.setAttribute(XMLAttributes.VALUE.toString(),
					probNode.getPurpose());
			additionalElement.addContent(propertyElement);
		}
		if (probNode.getRelevance() != ProbNode.defaultRelevance) {
			Element propertyElement = new Element(XMLTags.PROPERTY.toString());
			propertyElement.setAttribute(XMLAttributes.NAME.toString(),
					XMLTags.RELEVANCE.toString());
			propertyElement.setAttribute(XMLAttributes.VALUE.toString(),
					String.valueOf(probNode.getRelevance()));
			additionalElement.addContent(propertyElement);
		}
		for(String propertyKey : probNode.additionalProperties.keySet())
		{
			String propertyValue = probNode.additionalProperties.get(propertyKey);
			Element propertyElement = new Element(XMLTags.PROPERTY.toString());
			propertyElement.setAttribute(XMLAttributes.NAME.toString(), propertyKey);
			propertyElement.setAttribute(XMLAttributes.VALUE.toString(), propertyValue);
			additionalElement.addContent(propertyElement);
		}
		if (additionalElement.getChildren().size() > 0)
			variableElement.addContent(additionalElement);
	}

	protected void getCoordinates(Element variableElement, ProbNode probNode) {
		Element coordinatesElement = new Element(XMLTags.COORDINATES.toString());
		coordinatesElement.setAttribute(XMLAttributes.X.toString(), String
				.valueOf(new Double(probNode.getNode().getCoordinateX())
						.intValue()));
		coordinatesElement.setAttribute(XMLAttributes.Y.toString(), String
				.valueOf(new Double(probNode.getNode().getCoordinateY())
						.intValue()));
		variableElement.addContent(coordinatesElement);
	}

	protected void getCommment(Element variableElement, ProbNode probNode) {
		if (!probNode.getComment().isEmpty()) {
			CDATA cdata = new CDATA(probNode.getComment());
			variableElement.addContent(new Element(XMLTags.COMMENT.toString())
					.setContent(cdata));
		}
	}

	protected void getAlwaysObservedAttribute(Element variableElement,
			ProbNode probNode) {
		if (probNode.getVariable().isAlwaysObserved()) {
			variableElement.addContent(new Element(XMLTags.ALWAYS_OBSERVED
					.toString()));
		}
	}

	protected void getLinks(ProbNet probNet, Element probNetElement,
			Element linksElement) {
		if (probNet.getGraph().getLinks().size() > 0) {
			for (Link link : probNet.getGraph().getLinks()) {
				Element linkElement = new Element(XMLTags.LINK.toString());
				Element variableElement1 = new Element(
						XMLTags.VARIABLE.toString());
				variableElement1.setAttribute(XMLAttributes.NAME.toString(),
						((ProbNode) link.getNode1().getObject()).getName());
				if (((ProbNode) link.getNode1().getObject()).getVariable()
						.getTimeSlice() >= 0) {
					variableElement1.setAttribute(XMLAttributes.TIMESLICE
							.toString(), String.valueOf(((ProbNode) link
							.getNode1().getObject()).getVariable()
							.getTimeSlice()));
				}
				Element variableElement2 = new Element(
						XMLTags.VARIABLE.toString());
				variableElement2.setAttribute(XMLAttributes.NAME.toString(),
						((ProbNode) link.getNode2().getObject()).getName());
				if (((ProbNode) link.getNode2().getObject()).getVariable()
						.getTimeSlice() >= 0) {
					variableElement2.setAttribute(XMLAttributes.TIMESLICE
							.toString(), String.valueOf(((ProbNode) link
							.getNode2().getObject()).getVariable()
							.getTimeSlice()));
				}
				linkElement.addContent(variableElement1);
				linkElement.addContent(variableElement2);
				/*
				 * linkElement.setAttribute( XMLAttributes.VAR1.toString(), ( (
				 * ProbNode )link.getNode1().getObject() ).getName() );
				 * linkElement.setAttribute( XMLAttributes.VAR2.toString(), ( (
				 * ProbNode )link.getNode2().getObject() ).getName() );
				 */
				linkElement.setAttribute(XMLAttributes.DIRECTED.toString(),
						String.valueOf(link.isDirected()));
				if (link.hasRestrictions()) {
					getLinkRestriction(link, linkElement);
				}
				if (link.hasRevealingConditions()) {
					getRevelationConditions(link, linkElement);
				}
				// linkElement.addContent(varaibleElement)
				// TODO Write comment
				// TODO Write label
				// TODO Write additional additionalProperties
				linksElement.addContent(linkElement);
			}
			probNetElement.addContent(linksElement);
		}
	}

	/****
	 * Writes the revelation conditions for the link.
	 * 
	 * @param link
	 * @param linkElement
	 */
	protected void getRevelationConditions(Link link, Element linkElement) {
		ProbNode node = (ProbNode) link.getNode1().getObject();
		VariableType varType = node.getVariable().getVariableType();
		Element revelationConditions = new Element(
				XMLTags.REVELATION_CONDITIONS.toString());
		if (varType == VariableType.NUMERIC) {
			ArrayList<PartitionedInterval> intervals = link
					.getRevealingIntervals();
			for (PartitionedInterval partitionedInterval : intervals) {
				if (partitionedInterval.getLimits().length > 0) {
					int i = 0;
					for (double limit : partitionedInterval.getLimits()) {
						Element thresholdElement = new Element(
								XMLTags.THRESHOLD.toString());
						thresholdElement.setAttribute(
								XMLAttributes.VALUE.toString(),
								String.valueOf(limit));
						thresholdElement.setAttribute(
								XMLAttributes.BELONGS_TO.toString(),
								partitionedInterval.getBelongsTo(i));
						revelationConditions.addContent(thresholdElement);
						i++;
					}
				}
			}
		} else {

			ArrayList<State> states = link.getRevealingStates();
			for (State state : states) {
				Element stateElement = new Element(XMLTags.STATE.toString());
				stateElement.setAttribute(XMLAttributes.NAME.toString(),
						state.getName());
				revelationConditions.addContent(stateElement);
			}
		}
		linkElement.addContent(revelationConditions);
	}

	/*****
	 * Writes the link restriction
	 * 
	 * @param link
	 * @param linkElement
	 */
	protected void getLinkRestriction(Link link, Element linkElement) {
		double[] table = ((TablePotential) link.getRestrictionsPotential()).values;

		boolean hasRestriction = false;
		for (int i = 0; i < table.length; i++) {
			if (table[i] == 0.0) {
				hasRestriction = true;
			}
		}
		if (hasRestriction) {
			Potential potential = link.getRestrictionsPotential();
			Element restrictionPotential = new Element(
					XMLTags.POTENTIAL.toString());
			PotentialType potentialType = getPotentialType(link
					.getRestrictionsPotential());
			PotentialRole potentialRole = PotentialRole.LINK_RESTRICTION;
			restrictionPotential.setAttribute(XMLAttributes.TYPE.toString(),
					potentialType.toString());
			restrictionPotential.setAttribute(XMLAttributes.ROLE.toString(),
					potentialRole.toString());
			Element variables = new Element(XMLTags.VARIABLES.toString());
			Element variable1 = new Element(XMLTags.VARIABLE.toString());
			variable1.setAttribute(XMLAttributes.NAME.toString(), potential
					.getVariable(0).getName());
			Element variable2 = new Element(XMLTags.VARIABLE.toString());
			variable2.setAttribute(XMLAttributes.NAME.toString(), potential
					.getVariable(1).getName());
			variables.addContent(variable1);
			variables.addContent(variable2);
			Element valuesElement = new Element(XMLTags.VALUES.toString())
					.setText(getString(((TablePotential) link
							.getRestrictionsPotential()).values));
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
	protected void getPotentials(ProbNet probNet, Element probNetElement,
			Element potentialsElement) {
		// HashMap of declared TablePotentials
		HashMap<Potential, String> mapPotentialRefs = new HashMap<Potential, String>();
		ArrayList<Potential> potentials = probNet.getPotentials();
		if (potentials.size() > 0) {
			for (Potential potential : potentials) {
				Variable potentialVariable = null;
				if (potential.getVariables() == null) {
					potentialVariable = potential.getUtilityVariable();
				} else {
					potentialVariable = potential.getVariable(0);
				}
				// Do not write here policies
				if ((probNet.getProbNode(potentialVariable).getNodeType() != NodeType.DECISION) &&
						(potential.getPotentialRole() != PotentialRole.POLICY)) {
					getPotential(probNet, potential, potentialsElement,
							new Element(XMLTags.POTENTIAL.toString()),
							mapPotentialRefs);
				}
			}
			probNetElement.addContent(potentialsElement);
		}
	}
	
	/**
	 * @param potential
	 * @param potentialsElement
	 * @param potentialElement
	 * @param mapPotentialRefs
	 */
	protected void getPotential(ProbNet probNet, Potential potential,
			Element potentialsElement, Element potentialElement,
			HashMap<Potential, String> mapPotentialRefs) {
		PotentialType potentialType = getPotentialType(potential);
		PotentialRole potentialRole = getPotentialRole(probNet, potential);
		potentialElement.setAttribute(XMLAttributes.TYPE.toString(),
				potentialType.toString());
		potentialElement.setAttribute(XMLAttributes.ROLE.toString(),
				potentialRole.toString());
		// TODO add function attribute
		// TODO add comment child
		// TODO add aditionalProperties child
		getPotentialLabel(potential, potentialElement, probNet);

		/*
		 * switch (potentialRole) { case UTILITY: Variable utilityVariable =
		 * potential.getUtilityVariable(); if (utilityVariable != null) {
		 * Element utilityElement = new Element(
		 * XMLTags.UTILITY_VARIABLE.toString());
		 * utilityElement.setAttribute(XMLAttributes.NAME.toString(),
		 * utilityVariable.getName()); if (utilityVariable.getTimeSlice() >= 0)
		 * { utilityElement.setAttribute( XMLAttributes.TIMESLICE.toString(),
		 * String.valueOf(utilityVariable.getTimeSlice())); }
		 * potentialElement.addContent(utilityElement); } } Element
		 * valuesElement = null; switch (potentialType) { case TABLE:
		 * valuesElement = new Element(XMLTags.VALUES.toString())
		 * .setText(getString(((TablePotential) potential).values)); case
		 * SAME_AS_PREVIOUS: case CYCLE_LENGTH_SHIFT: case PRODUCT: case SUM:
		 * case UNIFORM: ArrayList<Variable> potentialVariables =
		 * potential.getVariables(); if (potentialVariables.size() > 0) {
		 * Element variablesElement = new Element(
		 * XMLTags.VARIABLES.toString()); for (Variable variable :
		 * potentialVariables) { Element variableElement = new Element(
		 * XMLTags.VARIABLE.toString());
		 * variableElement.setAttribute(XMLAttributes.NAME.toString(),
		 * variable.getName()); if (variable.getTimeSlice() >= 0) {
		 * variableElement.setAttribute( XMLAttributes.TIMESLICE.toString(),
		 * String.valueOf(variable.getTimeSlice())); }
		 * variablesElement.addContent(variableElement); } // Write var names of
		 * the table potential to the XML file
		 * potentialElement.addContent(variablesElement); } if (valuesElement !=
		 * null) { // Write table values to the XML file
		 * potentialElement.addContent(valuesElement); } if (potentialType ==
		 * PotentialType.TABLE) { if (((TablePotential)
		 * potential).getUncertainTable() != null) { Element
		 * uncertainValuesElement = getUncertainValuesElement(potential);
		 * potentialElement.addContent(uncertainValuesElement); } } break; case
		 * TREE_ADD: /*TreeADDPotential treePotential = (TreeADDPotential)
		 * potential; // Get the root node of the TreeADD
		 * 
		 * Variable topVariable = treePotential.getTopVariable();
		 * setXMLVariables(treePotential.getVariables(), potentialElement); //
		 * Write the variable of the root node as the top variable of // the //
		 * potential Element topVarElement = new
		 * Element(XMLTags.TOP_VARIABLE.toString());
		 * topVarElement.setAttribute(XMLAttributes.NAME.toString(),
		 * topVariable.getName()); potentialElement.addContent(topVarElement);
		 * // Branches of the topVariable Element branchesElement = new
		 * Element(XMLTags.BRANCHES.toString()); int branchIndex = 0; for (Node
		 * child : root.getChildren()) { // Recursive writing of every branch in
		 * the treeADD // structure
		 * branchesElement.addContent(getBranchElement(root, child,
		 * mapPotentialRefs, branchIndex++)); } // Write var names of the table
		 * potential to the XML file
		 * potentialElement.addContent(branchesElement);
		 * 
		 * 
		 * 
		 * TreeADDPotential treePotential = (TreeADDPotential) potential; // Get
		 * the root node of the TreeADD
		 * 
		 * Variable topVariable = treePotential.getTopVariable();
		 * setXMLVariables(treePotential.getVariables(), potentialElement); //
		 * Write the variable of the root node as the top variable of // the //
		 * potential Element topVarElement = new
		 * Element(XMLTags.TOP_VARIABLE.toString());
		 * topVarElement.setAttribute(XMLAttributes.NAME.toString(),
		 * topVariable.getName()); potentialElement.addContent(topVarElement);
		 * 
		 * // Branches of the topVariable Element branchesElement = new
		 * Element(XMLTags.BRANCHES.toString()); int branchIndex = 0; for
		 * (TreeADDBranch branch : treePotential.getBranches()) { // Recursive
		 * writing of every branch in the treeADD // structure
		 * branchesElement.addContent(getBranchElement(branch, topVariable); }
		 * // Write var names of the table potential to the XML file
		 * potentialElement.addContent(branchesElement); break; case ICIMODEL:
		 * ICIPotential iciPotential = (ICIPotential) potential; // Model
		 * Element Element modelElement = new Element(XMLTags.MODEL.toString());
		 * modelElement.setText(iciPotential.getClass()
		 * .getAnnotation(RelationType.class).name());
		 * potentialElement.addContent(modelElement); // Variables element
		 * Element varsElement = new Element(XMLTags.VARIABLES.toString()); for
		 * (Variable variable : iciPotential.getVariables()) { Element
		 * variableElement = new Element( XMLTags.VARIABLE.toString());
		 * variableElement.setAttribute("name", variable.getName());
		 * varsElement.addContent(variableElement); }
		 * potentialElement.addContent(varsElement); // Subpotentials element
		 * Element subpotentialsElement = new Element(
		 * XMLTags.SUBPOTENTIALS.toString()); Variable conditionedVariable =
		 * iciPotential.getVariables().get(0); // Noisy parameters for (int i =
		 * 1; i < iciPotential.getNumVariables(); ++i) { Variable parentVariable
		 * = iciPotential.getVariables().get(i); Element potentialChildElement =
		 * new Element( XMLTags.POTENTIAL.toString());
		 * potentialChildElement.setAttribute("type", "Table"); Element
		 * variablesElement = new Element( XMLTags.VARIABLES.toString());
		 * Element conditionedVariableElement = new Element(
		 * XMLTags.VARIABLE.toString());
		 * conditionedVariableElement.setAttribute("name",
		 * conditionedVariable.getName()); Element parentVariableElement = new
		 * Element( XMLTags.VARIABLE.toString());
		 * parentVariableElement.setAttribute("name", parentVariable.getName());
		 * variablesElement.addContent(conditionedVariableElement);
		 * variablesElement.addContent(parentVariableElement); Element
		 * parameterValuesElement = new Element( XMLTags.VALUES.toString());
		 * parameterValuesElement.setText(getString(iciPotential
		 * .getNoisyParameters(parentVariable)));
		 * potentialChildElement.addContent(variablesElement);
		 * potentialChildElement.addContent(parameterValuesElement);
		 * subpotentialsElement.addContent(potentialChildElement); } // Leaky
		 * parameters Element potentialChildElement = new Element(
		 * XMLTags.POTENTIAL.toString());
		 * potentialChildElement.setAttribute("type", "Table"); Element
		 * variablesElement = new Element(XMLTags.VARIABLES.toString()); Element
		 * conditionedVariableElement = new Element(
		 * XMLTags.VARIABLE.toString());
		 * conditionedVariableElement.setAttribute("name",
		 * conditionedVariable.getName());
		 * variablesElement.addContent(conditionedVariableElement); Element
		 * parameterValuesElement = new Element( XMLTags.VALUES.toString());
		 * parameterValuesElement.setText(getString(iciPotential
		 * .getLeakyParameters()));
		 * potentialChildElement.addContent(variablesElement);
		 * potentialChildElement.addContent(parameterValuesElement);
		 * subpotentialsElement.addContent(potentialChildElement);
		 * potentialElement.addContent(subpotentialsElement); break; }
		 */
		potentialsElement.addContent(potentialElement);
	}

	/**
	 * 
	 * @param potential
	 * @param potentialElement
	 */
	protected void getPotentialLabel(Potential potential,
			Element potentialElement, ProbNet probNet) {

		switch (getPotentialRole(probNet, potential)) {
		case UTILITY:
			Variable utilityVariable = potential.getUtilityVariable();
			// it could be null in Branches potentials
			if (utilityVariable != null) {
				Element utilityElement = new Element(
						XMLTags.UTILITY_VARIABLE.toString());
				utilityElement.setAttribute(XMLAttributes.NAME.toString(),
						utilityVariable.getName());
				if (utilityVariable.getTimeSlice() >= 0) {
					utilityElement.setAttribute(
							XMLAttributes.TIMESLICE.toString(),
							String.valueOf(utilityVariable.getTimeSlice()));
				}
				potentialElement.addContent(utilityElement);
			}
		}
		Element valuesElement = null;
		switch (getPotentialType(potential)) {
		case TABLE:
			valuesElement = new Element(XMLTags.VALUES.toString())
					.setText(getString(((TablePotential) potential).values));
		case SAME_AS_PREVIOUS:
		case CYCLE_LENGTH_SHIFT:
		case PRODUCT:
		case SUM:
		case UNIFORM:
			// common code for table and uniform, there is no break in table
			ArrayList<Variable> potentialVariables = potential.getVariables();
			if (potentialVariables.size() != 0) {
				setXMLVariables(potentialVariables, potentialElement);
			}
			if (valuesElement != null) {
				// Write table values to the XML file
				potentialElement.addContent(valuesElement);
			}
			if (potential.getPotentialType() == PotentialType.TABLE) {
				if (((TablePotential) potential).getUncertainTable() != null) {
					Element uncertainValuesElement = getUncertainValuesElement(potential);
					potentialElement.addContent(uncertainValuesElement);
				}
			}
			break;
		case TREE_ADD:
			TreeADDPotential treePotential = (TreeADDPotential) potential;
			// Get the root node of the TreeADD
			Variable topVariable = treePotential.getTopVariable();
			// union of intervals must cover the whole range of the
			// numeric variable
			if (topVariable.getVariableType() == VariableType.NUMERIC) {
				Float minDomainLimit = (float) topVariable
						.getPartitionedInterval().getMin();
				Float maxDomainLimit = (float) topVariable
						.getPartitionedInterval().getMax();
				boolean isLeftClosed = topVariable.getPartitionedInterval()
						.isLeftClosed(); // true -> [)
				boolean isRightClosed = topVariable.getPartitionedInterval()
						.isRightClosed();
				boolean minBelongsToLeftDomain = !isLeftClosed;
				boolean maxBelongsToLeftDomain = isRightClosed;
				ArrayList<TreeADDBranch> branches = treePotential.getBranches();
				/*// Checking limits of the domain interval
				if (!(branches.get(0).getMinThreshold().getLimit() == minDomainLimit && branches
						.get(0).getMinThreshold().belongsToLeft() == minBelongsToLeftDomain)) {
					throw new RuntimeException(
							"Minimum limit of top variable domain doesn not match with first minimun limit of first branch");
				} else if (!(branches.get(branches.size() - 1)
						.getMaxThreshold().getLimit() == maxDomainLimit && branches
						.get(branches.size() - 1).getMaxThreshold()
						.belongsToLeft() == maxBelongsToLeftDomain)) {
					throw new RuntimeException(
							"Maximum limit of top variable domain does not match with first maximun limit of last branch");
				}
				// Checkeing branch limits
				for (int i = 1; i < branches.size(); i++) {
					if (!(branches.get(i - 1).getMaxThreshold().equals(branches
							.get(i).getMinThreshold()))) {
						throw new RuntimeException(
								"union of intervals must cover the whole range of the top variables");
					}
				}*/
			}
			setXMLVariables(treePotential.getVariables(), potentialElement);
			// Write the variable of the root node as the top variable of
			// the
			// potential
			Element topVarElement = new Element(XMLTags.TOP_VARIABLE.toString());
			topVarElement.setAttribute(XMLAttributes.NAME.toString(),
					topVariable.getName());
			potentialElement.addContent(topVarElement);
			// Branches of the topVariable
			Element branchesElement = new Element(XMLTags.BRANCHES.toString());
			for (TreeADDBranch branch : treePotential.getBranches()) {
				// Recursive writing of every branch in the treeADD
				// structure
				branchesElement.addContent(getBranchElement(branch,
						topVariable, probNet));
			}
			// Write var names of the table potential to the XML file
			potentialElement.addContent(branchesElement);
			break;
		case ICIMODEL:
			ICIPotential iciPotential = (ICIPotential) potential;
			// Model Element
			Element modelElement = new Element(XMLTags.MODEL.toString());
			modelElement.setText(iciPotential.getClass()
					.getAnnotation(RelationPotentialType.class).name());
			potentialElement.addContent(modelElement);
			// Variables element
			Element varsElement = new Element(XMLTags.VARIABLES.toString());
			for (Variable variable : iciPotential.getVariables()) {
				Element variableElement = new Element(
						XMLTags.VARIABLE.toString());
				variableElement.setAttribute("name", variable.getName());
				varsElement.addContent(variableElement);
			}
			potentialElement.addContent(varsElement);
			// Subpotentials element
			Element subpotentialsElement = new Element(
					XMLTags.SUBPOTENTIALS.toString());
			Variable conditionedVariable = iciPotential.getVariables().get(0);
			// Noisy parameters
			for (int i = 1; i < iciPotential.getNumVariables(); ++i) {
				Variable parentVariable = iciPotential.getVariables().get(i);
				Element potentialChildElement = new Element(
						XMLTags.POTENTIAL.toString());
				potentialChildElement.setAttribute("type", "Table");
				Element variablesElement = new Element(
						XMLTags.VARIABLES.toString());
				Element conditionedVariableElement = new Element(
						XMLTags.VARIABLE.toString());
				conditionedVariableElement.setAttribute("name",
						conditionedVariable.getName());
				Element parentVariableElement = new Element(
						XMLTags.VARIABLE.toString());
				parentVariableElement.setAttribute("name",
						parentVariable.getName());
				variablesElement.addContent(conditionedVariableElement);
				variablesElement.addContent(parentVariableElement);
				Element parameterValuesElement = new Element(
						XMLTags.VALUES.toString());
				parameterValuesElement.setText(getString(iciPotential
						.getNoisyParameters(parentVariable)));
				potentialChildElement.addContent(variablesElement);
				potentialChildElement.addContent(parameterValuesElement);
				subpotentialsElement.addContent(potentialChildElement);
			}
			// Leaky parameters
			Element potentialChildElement = new Element(
					XMLTags.POTENTIAL.toString());
			potentialChildElement.setAttribute("type", "Table");
			Element variablesElement = new Element(XMLTags.VARIABLES.toString());
			Element conditionedVariableElement = new Element(
					XMLTags.VARIABLE.toString());
			conditionedVariableElement.setAttribute("name",
					conditionedVariable.getName());
			variablesElement.addContent(conditionedVariableElement);
			Element parameterValuesElement = new Element(
					XMLTags.VALUES.toString());
			parameterValuesElement.setText(getString(iciPotential
					.getLeakyParameters()));
			potentialChildElement.addContent(variablesElement);
			potentialChildElement.addContent(parameterValuesElement);
			subpotentialsElement.addContent(potentialChildElement);
			potentialElement.addContent(subpotentialsElement);
			break;
		}
	}

	protected void getSubtreePotentialLabel(Potential potential,
			Element potentialElement, ProbNet probNet) {
		TreeADDPotential treePotential = (TreeADDPotential) potential;
		// Get the root node of the TreeADD
		Variable topVariable = treePotential.getTopVariable();
		// union of intervals must cover the whole range of the
		// numeric variable
		if (topVariable.getVariableType() == VariableType.NUMERIC) {
			Float minDomainLimit = (float) topVariable.getPartitionedInterval()
					.getMin();
			Float maxDomainLimit = (float) topVariable.getPartitionedInterval()
					.getMax();
			boolean isLeftClosed = topVariable.getPartitionedInterval()
					.isLeftClosed(); // true -> [)
			boolean isRightClosed = topVariable.getPartitionedInterval()
					.isRightClosed();
			boolean minBelongsToLeftDomain = !isLeftClosed;
			boolean maxBelongsToLeftDomain = isRightClosed;
			ArrayList<TreeADDBranch> branches = treePotential.getBranches();
			// Checking limits of the domain interval
			if (!(branches.get(0).getMinThreshold().getLimit() == minDomainLimit && branches
					.get(0).getMinThreshold().belongsToLeft() == minBelongsToLeftDomain)) {
				throw new RuntimeException(
						"Minimum limit of top variable domain doesn�t match with first minimun limit of first branch");
			} else if (!(branches.get(branches.size() - 1).getMaxThreshold()
					.getLimit() == maxDomainLimit && branches
					.get(branches.size() - 1).getMaxThreshold().belongsToLeft() == maxBelongsToLeftDomain)) {
				throw new RuntimeException(
						"Maximum limit of top variable domain doesn�t match with first maximun limit of last branch");
			}
			// Checkeing branch limits
			for (int i = 1; i < branches.size(); i++) {
				if (!(branches.get(i - 1).getMaxThreshold().equals(branches
						.get(i).getMinThreshold()))) {
					throw new RuntimeException(
							"union of intervals must cover the whole range of the top variables");
				}
			}
		}
		// setXMLVariables(treePotential.getVariables(), potentialElement);
		// Write the variable of the root node as the top variable of
		// the
		// potential
		Element topVarElement = new Element(XMLTags.TOP_VARIABLE.toString());
		topVarElement.setAttribute(XMLAttributes.NAME.toString(),
				topVariable.getName());
		potentialElement.addContent(topVarElement);
		// Branches of the topVariable
		Element branchesElement = new Element(XMLTags.BRANCHES.toString());
		for (TreeADDBranch branch : treePotential.getBranches()) {
			// Recursive writing of every branch in the treeADD
			// structure
			branchesElement.addContent(getBranchElement(branch, topVariable,
					probNet));
		}
		// Write var names of the table potential to the XML file
		potentialElement.addContent(branchesElement);
	}

	/**
	 * 
	 * @param potential
	 * @return
	 */

	protected Element getUncertainValuesElement(Potential potential) {
		Element uncertainValuesElement = new Element(
				XMLTags.UNCERTAIN_VALUES.toString());
		UncertainValue[] table = ((TablePotential) potential)
				.getUncertainTable();
		int size = table.length;
		for (int i = 0; i < size; i++) {
			UncertainValue auxValue = table[i];
			Element auxUncertain = getUncertainValueElement(auxValue);
			uncertainValuesElement.addContent(auxUncertain);
		}
		return uncertainValuesElement;
	}

	/**
	 * 
	 * @param auxValue
	 * @return
	 */
	protected Element getUncertainValueElement(UncertainValue auxValue) {
		Element elem;
		elem = new Element(XMLTags.VALUE.toString());
		if (auxValue != null) {
			String nameDist = auxValue.getProbDensityFunction().getType()
					.toString();
			elem.setAttribute(XMLAttributes.DISTRIBUTION.toString(), nameDist);
			String nameParam = auxValue.getName();
			if (nameParam != null) {
				elem.setAttribute(XMLAttributes.NAME.toString(), nameParam);
			}
			elem.setText(getString(auxValue.getProbDensityFunction()
					.getParameters()));
		}
		return elem;
	}

	/**
	 * 
	 * @param potentialVariables
	 * @param targetElement
	 */
	protected void setXMLVariables(ArrayList<Variable> potentialVariables,
			Element targetElement) {
		if (potentialVariables.size() > 0) {
			Element variablesElement = new Element(XMLTags.VARIABLES.toString());
			for (Variable variable : potentialVariables) {
				Element variableElement = new Element(
						XMLTags.VARIABLE.toString());
				variableElement.setAttribute(XMLAttributes.NAME.toString(),
						variable.getName());
				if (variable.getTimeSlice() >= 0) {
					variableElement.setAttribute(
							XMLAttributes.TIMESLICE.toString(),
							String.valueOf(variable.getTimeSlice()));
				}
				variablesElement.addContent(variableElement);
			}
			// Write var names of the table potential to the XML file
			targetElement.addContent(variablesElement);
		}
	}

	/**
	 * Writes recursively the structure of the subtree pointed by
	 * <code>node</code> It's too large: split it?
	 * 
	 * @param parent
	 * @param source
	 * @param mapPotentialRefs
	 * @param branchIndex
	 * @return <code>Element</code> containing tree data
	 */
	/*
	 * protected Element getBranchElement(Node parent, Node source,
	 * HashMap<Potential, String> mapPotentialRefs, int branchIndex) { Element
	 * branchElement = new Element(XMLTags.BRANCH.toString()); // Read the
	 * branch element Variable parentVar = (Variable) parent.getObject(); Link
	 * link = source.getGraph().getLink(parent, source, true); // Is there any
	 * information attached to this branch? if (link instanceof LabelledLink) {
	 * LabelledLink labelledLink = (LabelledLink) link; if
	 * (!(labelledLink.getLabel() instanceof BranchData)) { throw new
	 * RuntimeException("Expected BranchData class: found " +
	 * labelledLink.getLabel().getClass().getName()); } // Extract the branch
	 * data BranchData branchData = (BranchData) labelledLink.getLabel(); // If
	 * the variable is numeric, its intervals must be written if
	 * (parentVar.getVariableType() == VariableType.NUMERIC) { Element
	 * intervalElement = new Element( XMLTags.INTERVAL.toString());
	 * HashSet<BranchInterval> branchIntervals = branchData
	 * .getBranchIntervals(); if (branchIntervals.size() != 1) { throw new
	 * RuntimeException( "Multiple intervals not supported yet"); } // TODO:
	 * union of intervals must cover the whole range of the // numeric variable
	 * // Export the left and right values of the interval. Closed/Open //
	 * attribute must be taken into account for (BranchInterval o :
	 * branchIntervals) { Element leftThresholdElement = new Element(
	 * XMLTags.THRESHOLD.toString()); leftThresholdElement.setAttribute(
	 * XMLAttributes.VALUE.toString(), String.valueOf(o.getLeft()));
	 * leftThresholdElement.setAttribute(XMLAttributes.BELONGS_TO .toString(),
	 * o.isLeftClosed() ? XMLValues.RIGHT.toString() :
	 * XMLValues.LEFT.toString());
	 * intervalElement.addContent(leftThresholdElement); Element
	 * rightThresholdElement = new Element( XMLTags.THRESHOLD.toString());
	 * rightThresholdElement.setAttribute( XMLAttributes.VALUE.toString(),
	 * String.valueOf(o.getRight()));
	 * rightThresholdElement.setAttribute(XMLAttributes.BELONGS_TO .toString(),
	 * o.isRightClosed() ? XMLValues.LEFT.toString() :
	 * XMLValues.RIGHT.toString());
	 * intervalElement.addContent(rightThresholdElement); } // Append the
	 * information to the element to be exported
	 * branchElement.addContent(intervalElement); } else { // TODO: test
	 * cardinality of variable states and InnerNode HashSet<State> branchStates
	 * = branchData.getBranchStates(); if
	 * (FORMAT_VERSION_NUMBER.contentEquals("0.0.1")) { for (State o :
	 * branchStates) { String varStateName = o.getName();
	 * branchElement.addContent(new Element(XMLTags.STATE
	 * .toString()).setAttribute( XMLAttributes.NAME.toString(), varStateName));
	 * } } else { Element states = new Element(XMLTags.STATES.toString()); for
	 * (State o : branchStates) { String varStateName = o.getName();
	 * states.addContent(new Element(XMLTags.STATE.toString())
	 * .setAttribute(XMLAttributes.NAME.toString(), varStateName)); }
	 * branchElement.addContent(states); } // Export every state } } else { //
	 * The branch is not labeled, so states order of the branching // variable
	 * is used String varStateName = parentVar.getStateName(branchIndex);
	 * branchElement.addContent(new Element(XMLTags.STATE.toString())
	 * .setAttribute(XMLAttributes.NAME.toString(), varStateName)); } // If this
	 * branch leads to a new subtree... if (source.getObject().getClass() ==
	 * Variable.class) { Variable topVar = (Variable) source.getObject(); //
	 * Create a new subtree as a TreeADD Potential Element innerPotentialElement
	 * = new Element( XMLTags.POTENTIAL.toString());
	 * innerPotentialElement.setAttribute(XMLAttributes.TYPE.toString(),
	 * PotentialType.TREE_ADD.toString()); // Write the branching variable of
	 * this subtree Element topVarElement = new
	 * Element(XMLTags.TOP_VARIABLE.toString());
	 * topVarElement.setAttribute(XMLAttributes.NAME.toString(),
	 * topVar.getName()); innerPotentialElement.addContent(topVarElement); //
	 * Create every defined branch for this node Element branchesElement = new
	 * Element(XMLTags.BRANCHES.toString()); int newBranchIndex = 0; for (Node
	 * child : source.getChildren()) { // Recursive writing of the contents of
	 * the subtree branchesElement.addContent(getBranchElement(source, child,
	 * mapPotentialRefs, newBranchIndex++)); }
	 * innerPotentialElement.addContent(branchesElement);
	 * branchElement.addContent(innerPotentialElement); } else if
	 * (source.getObject() instanceof Potential) { // Found a leaf of the
	 * TreeADD structure Potential potential = (Potential) source.getObject();
	 * PotentialType potentialType = getPotentialType(potential); Element
	 * potentialElement = new Element(XMLTags.POTENTIAL.toString()); // Is this
	 * potential already defined? if (mapPotentialRefs.containsKey(potential)) {
	 * // Use REF tag, to reduce storage space String comment =
	 * mapPotentialRefs.get(potential);
	 * potentialElement.setAttribute(XMLAttributes.REF.toString(), comment); }
	 * else { // Create a new potential
	 * potentialElement.setAttribute(XMLAttributes.TYPE.toString(),
	 * potentialType.toString()); if (source.getNumParents() > 1) { // Only
	 * makes sense to assign a name to those potentials // referenced in more
	 * than a branch String comment = potential.getComment(); if
	 * (comment.length() == 0) { // If the potential have no name, a invented
	 * one is // assigned comment = potential.getClass().getSimpleName() + "@@"
	 * + String.valueOf(mapPotentialRefs.size()); } // Avoid duplicated names if
	 * (mapPotentialRefs.containsValue(comment)) { throw new RuntimeException(
	 * "Duplicated label on different potentials: " + comment); } // Store the
	 * potential for future reuse mapPotentialRefs.put(potential, comment);
	 * potentialElement.setAttribute( XMLAttributes.LABEL.toString(), comment);
	 * } ArrayList<Variable> potentialVariables = potential .getVariables(); if
	 * (potentialVariables.size() > 0) { Element variablesElement = new Element(
	 * XMLTags.VARIABLES.toString()); for (Variable variable :
	 * potentialVariables) { variablesElement.addContent(new Element(
	 * XMLTags.VARIABLE.toString()).setAttribute( XMLAttributes.NAME.toString(),
	 * variable.getName())); } // Write var names of the table potential to the
	 * XML file potentialElement.addContent(variablesElement); } // Check if
	 * this type of potential is supported if (potential instanceof
	 * TablePotential) { // Write the table values Element valuesElement = new
	 * Element( XMLTags.VALUES.toString()) .setText(getString(((TablePotential)
	 * potential).values)); potentialElement.addContent(valuesElement); // Write
	 * the uncertain values if (((TablePotential) potential).getUncertainTable()
	 * != null) { Element uncertainValuesElement =
	 * getUncertainValuesElement(potential);
	 * potentialElement.addContent(uncertainValuesElement); } } else { throw new
	 * RuntimeException(
	 * "Potential type not supported for inner potentials of a TreeADD: " +
	 * potential.getClass().getName()); } }
	 * branchElement.addContent(potentialElement); } else { throw new
	 * RuntimeException("Unexpected class: found " +
	 * source.getClass().getName()); } return branchElement; }
	 */
	/**
	 * @author myebra
	 * 
	 * @param branch
	 * @param topVariable
	 * @return
	 */
	protected Element getBranchElement(TreeADDBranch branch,
			Variable topVariable, ProbNet probNet) {
		Element branchElement = new Element(XMLTags.BRANCH.toString());
		// Read the branch element

		if (topVariable.getVariableType() == VariableType.NUMERIC) {
			Element intervalElement = new Element(XMLTags.THRESHOLDS.toString());
			// Export the left and right values of the interval. Closed/Open
			// attribute must be taken into account
			Element minThresholdElement = new Element(
					XMLTags.THRESHOLD.toString());
			minThresholdElement.setAttribute(XMLAttributes.VALUE.toString(),
					String.valueOf(branch.getMinThreshold().getLimit()));
			minThresholdElement.setAttribute(
					XMLAttributes.BELONGS_TO.toString(),
					branch.getMinThreshold().belongsToLeft() ? XMLValues.LEFT
							.toString() : XMLValues.RIGHT.toString());
			intervalElement.addContent(minThresholdElement);
			Element maxThresholdElement = new Element(
					XMLTags.THRESHOLD.toString());
			maxThresholdElement.setAttribute(XMLAttributes.VALUE.toString(),
					String.valueOf(branch.getMaxThreshold().getLimit()));
			maxThresholdElement.setAttribute(
					XMLAttributes.BELONGS_TO.toString(),
					branch.getMaxThreshold().belongsToLeft() ? XMLValues.LEFT
							.toString() : XMLValues.RIGHT.toString());
			intervalElement.addContent(maxThresholdElement);

			// Append the information to the element to be exported
			branchElement.addContent(intervalElement);
		} else if (topVariable.getVariableType() == VariableType.FINITE_STATES 
				|| topVariable.getVariableType() == VariableType.DISCRETIZED) {
			// TODO: test cardinality of variable states and InnerNode
			ArrayList<State> branchStates = branch.getBranchStates();

			Element states = new Element(XMLTags.STATES.toString());
			for (State state : branchStates) {
				String varStateName = state.getName();
				states.addContent(new Element(XMLTags.STATE.toString())
						.setAttribute(XMLAttributes.NAME.toString(),
								varStateName));
			}
			branchElement.addContent(states);
		}

		Potential potential = branch.getPotential();
		Element potentialElement = new Element(XMLTags.POTENTIAL.toString());
		PotentialType potentialType = getPotentialType(potential);
		// In trees potential role is assumed to be the same as the tree role
		// potential
		// so it is not necessary to indicate
		// PotentialRole potentialRole = getPotentialRole(probNet, potential);
		potentialElement.setAttribute(XMLAttributes.TYPE.toString(),
				potentialType.toString());
		// potentialElement.setAttribute(XMLAttributes.ROLE.toString(),
		// potentialRole.toString());
		if (!(potential instanceof TreeADDPotential)) {
			getPotentialLabel(potential, potentialElement, probNet);// adds to
																	// potentialElement
																	// all
																	// related
																	// to it
		} else if (potential instanceof TreeADDPotential) { // subtrees are
															// treated different
															// only shows top
															// Variable tag
			getSubtreePotentialLabel(potential, potentialElement, probNet);
		}
		branchElement.addContent(potentialElement);

		return branchElement;
	}

	protected String getString(double[] table) {
		StringBuffer stringBuffer = new StringBuffer();
		for (double value : table) {
			stringBuffer.append(String.valueOf(value) + " ");
		}
		return stringBuffer.toString();
	}

	/**
	 * @param probNet
	 *            . <code>ProbNet</code>
	 * @return <code>String</code>
	 */
	protected String getXMLNetworkType(ProbNet probNet) {
		NetworkTypeManager networkTypeManager = new NetworkTypeManager ();
		return networkTypeManager.getName(probNet.getNetworkType());
	}

	protected PotentialRole getPotentialRole(ProbNet probNet, Potential potential) {
		if (potential.getUtilityVariable() != null) { // ||
														// potential.getNumVariables()==0)
														// {
			return PotentialRole.UTILITY;
		}
		Variable variable = potential.getVariable(0);
		ProbNode probNode = probNet.getProbNode(variable);
		NodeType nodeType = probNode.getNodeType(); 
		if (nodeType == NodeType.CHANCE) {
			return PotentialRole.CONDITIONAL_PROBABILITY;
		} else if (nodeType == NodeType.DECISION) {
			return PotentialRole.POLICY;
		}
		// Extend here with more potentials roles
		return null;
	}

	/**
	 * @return XMLPotentialType
	 * @version 1.0
	 * @version 1.1 - Added TreeADDPotential detection (2011 04 21)
	 */
	protected PotentialType getPotentialType(Potential potential) {
		@SuppressWarnings("rawtypes")
		Class potentialClass = potential.getClass();
		if (potentialClass == TablePotential.class) {
			return PotentialType.TABLE;
		} else if ((potentialClass == MaxPotential.class)
				|| (potentialClass == MinPotential.class)
				|| (potentialClass == TuningPotential.class)) {
			return PotentialType.ICIMODEL;
		} else if (potentialClass == TreeADDPotential.class) {
			return PotentialType.TREE_ADD;
		} else if (potentialClass == UniformPotential.class) {
			return PotentialType.UNIFORM;
		} else if (potentialClass == SameAsPrevious.class) {
			return PotentialType.SAME_AS_PREVIOUS;
		} else if (potentialClass == CycleLengthShift.class) {
			return PotentialType.CYCLE_LENGTH_SHIFT;
		} else if (potentialClass == SumPotential.class) {
			return PotentialType.SUM;
		} else if (potentialClass == ProductPotential.class) {
			return PotentialType.PRODUCT;
		}
		// TODO To be extended with more potentials types
		return null;
	}

	/**
	 * transform a HTML string in a pure String by a full substitution of the
	 * special HTML characters "<" and ">" in the equivalent "SymbolLT" and
	 * "SymbolGT" Please, pay attention that the equivalent format "&lt" and
	 * "&gt" are not used here as JDOM is using the character "&" to start a
	 * definition of an entity Ref class, so we need to avoid it.
	 */
	protected String htmlToText(String htmlSection) {
		String result = htmlSection;
		result = result.replaceAll("<", "SymbolLT");
		result = result.replaceAll(">", "SymbolGT");
		return result;
	}
	
	// TODO OOPN start
    protected void getOOPN (OOPNet OOPNet, Element probNetElement, Element oonElement)
    {
        if (OOPNet.getClasses ().size () > 0)
        {
            Element classesElement = new Element (XMLTags.CLASSES.toString ());
            for (String className : ((OOPNet) OOPNet).getClasses ().keySet ())
            {
                Element classElement = new Element (XMLTags.CLASS.toString ());
                classElement.setAttribute (new Attribute ("name", className));
                writeXMLProbNet(((OOPNet) OOPNet).getClasses ().get (className), classElement);
                classesElement.addContent (classElement);
            }
            oonElement.addContent (classesElement);
        }
        
        if (OOPNet.getInstances ().size () > 0)
        {
            Element instancesElement = new Element (XMLTags.INSTANCES.toString ());
            for (Instance instance : ((OOPNet) OOPNet).getInstances ().values ())
            {
                Element instanceElement = new Element (XMLTags.INSTANCE.toString ());
                instanceElement.setAttribute (new Attribute ("name", instance.getName ()));
                instanceElement.setAttribute (new Attribute ("class",
                                                             instance.getClassNet ().getName ()));
                instanceElement.setAttribute (new Attribute ("isInput",
                                                             Boolean.toString (instance.isInput ())));
                instanceElement.setAttribute (new Attribute ("arity", instance.getArity().toString()));
                instancesElement.addContent (instanceElement);
            }
            oonElement.addContent (instancesElement);
            if (OOPNet.getReferenceLinks ().size () > 0)
            {
                Element instanceLinksElement = new Element (XMLTags.REFERENCE_LINKS.toString ());
                for (ReferenceLink link : OOPNet.getReferenceLinks ())
                {
                    Element linkElement = new Element (XMLTags.REFERENCE_LINK.toString ());
                    if(link instanceof InstanceReferenceLink)
                    {
                    	InstanceReferenceLink instanceLink = (InstanceReferenceLink)link;                  	
						linkElement.setAttribute(new Attribute("type", "instance"));
						linkElement.setAttribute(new Attribute("source",
								instanceLink.getSourceInstance().getName()));
						linkElement.setAttribute(new Attribute("destination",
								instanceLink.getDestInstance().getName()));
						linkElement.setAttribute(new Attribute("parameter",
								instanceLink.getDestSubInstance().getName()));
                    }else if (link instanceof NodeReferenceLink)
                    {
                    	NodeReferenceLink nodeLink = (NodeReferenceLink)link;                  	
                    	
						linkElement.setAttribute(new Attribute("type", "node"));
						linkElement.setAttribute(new Attribute("source",
								nodeLink.getSourceNode().getName()));
						linkElement.setAttribute(new Attribute("destination",
								nodeLink.getDestinationNode().getName()));                    	
                    }
					instanceLinksElement.addContent(linkElement);
                }
                oonElement.addContent (instanceLinksElement);
            }
        }
        probNetElement.addContent (oonElement);
    }
    // TODO OOPN end    
}
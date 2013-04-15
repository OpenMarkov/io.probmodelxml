/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.FilenameUtils;
import org.jdom2.DataConversionException;
import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.input.SAXBuilder;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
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
import org.openmarkov.core.model.network.modelUncertainty.TypeProbDensityFunction;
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
import org.openmarkov.core.model.network.potential.WeibullPotential;
import org.openmarkov.core.model.network.potential.canonical.ICIPotential;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.canonical.MinPotential;
import org.openmarkov.core.model.network.potential.canonical.TuningPotential;
import org.openmarkov.core.model.network.potential.plugin.RelationPotentialType;
import org.openmarkov.core.model.network.potential.treeadd.Threshold;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.model.network.type.plugin.NetworkTypeManager;
import org.openmarkov.core.oopn.Instance;
import org.openmarkov.core.oopn.Instance.ParameterArity;
import org.openmarkov.core.oopn.InstanceReferenceLink;
import org.openmarkov.core.oopn.NodeReferenceLink;
import org.openmarkov.core.oopn.OOPNet;
import org.openmarkov.core.oopn.ReferenceLink;
import org.openmarkov.core.oopn.exception.InstanceAlreadyExistsException;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;
import org.openmarkov.io.probmodel.strings.XMLValues;

/**
 * @author manuel
 * @author mpalacios Properties object was deprecated for basic
 *         additionalProperties. ProbNet initialization was fixed. Method to get
 *         network comments was added.
 */
@FormatType(name = "PGMXReader", extension = "pgmx", description = "OpenMarkov", role = "Reader")
public class PGMXReader
    implements
        ProbNetReader
{
    // Attributes
    protected String version;

    /**
     * @param netName = path + network name + extension. <code>String</code>
     * @return The <code>ProbNet</code> readed or <code>null</code>
     */
    public ProbNetInfo loadProbNet (String netName)
        throws ParserException
    {
        FileInputStream file;
        try
        {
            file = new FileInputStream (netName);
        }
        catch (FileNotFoundException e)
        {
            throw new ParserException ("File " + netName + " not found.");
        }
        return loadProbNet (file, netName);
    }

    /**
     * @param netName = path + network name + extension. <code>String</code>
     * @return The <code>ProbNet</code> readed or <code>null</code>
     */
    public ProbNetInfo loadProbNet (InputStream file, String netName)
        throws ParserException
    {
        SAXBuilder builder = new SAXBuilder ();
        Document document = null;
        ProbNet probNet = null;
        List<EvidenceCase> evidence = null;
        try
        {
            document = builder.build (file);
        }
        catch (JDOMException e)
        {
            throw new ParserException ("Can not parse XML document " + netName + ".");
        }
        catch (IOException e)
        {
            throw new ParserException ("General Input/Output error reading " + netName + ".");
        }
        Element root = document.getRootElement ();
        version = root.getAttributeValue (XMLAttributes.FORMAT_VERSION.toString ());
        probNet = getProbNet (root, netName);
        evidence = getEvidence (root, probNet);
        getPolicies (root, probNet);
        return new ProbNetInfo (probNet, evidence);
    }

    /**
     * @param root
     * @param netName
     * @return
     * @throws ParserException
     */
    protected ProbNet getProbNet (Element root, String netName)
        throws ParserException
    {
        return getProbNet (root, netName, new HashMap<String, ProbNet> ());
    }

    /**
     * @param root
     * @param netName
     * @param classes
     * @return
     * @throws ParserException
     */
    protected ProbNet getProbNet (Element root, String netName, Map<String, ProbNet> classes)
        throws ParserException
    {
        ProbNet probNet = null;
        Element xMLProbNet = root.getChild (XMLTags.PROB_NET.toString ());
        if (xMLProbNet != null)
        {// Read prob net
            // = xMLProbNet.getAttribute(XMLAttributes.TYPE.toString());
            NetworkType networkType = getNetworkType (xMLProbNet);
            // TODO OOPN start
            if (xMLProbNet.getChild (XMLTags.OOPN.toString ()) != null)
            {
                probNet = new OOPNet (networkType);
            }
            else
            {
                // TODO OOPN end
                probNet = new ProbNet (networkType);
            }
            getAdditionalConstraints (probNet, xMLProbNet);
            // TODO Read Inference options
            // TODO Read Policies
            probNet = getConstraints (xMLProbNet, probNet);
            probNet.setComment (getComment (xMLProbNet));
            probNet.setName (FilenameUtils.getName (netName));
            getDecisionCriteria (xMLProbNet, probNet);
            getVariables (xMLProbNet, probNet);
            getLinks (xMLProbNet, probNet);
            getPotentials (xMLProbNet, probNet);
            getAgents (xMLProbNet, probNet);
            getAdditionalProperties (xMLProbNet, probNet);
            // TODO OOPN start
            getOOPN (netName, xMLProbNet, probNet, classes);
            // TODO OOPN end
        }
        return probNet;
    }

    protected void getAdditionalProperties (Element root, ProbNet probNet)
    {
        Element xmlAdditionalProperties = root.getChild (XMLTags.ADDITIONAL_PROPERTIES.toString ());
        if (xmlAdditionalProperties != null)
        {
            List<Element> propertiesListElement = xmlAdditionalProperties.getChildren ();
            if (propertiesListElement != null && propertiesListElement.size () > 0)
            {
                for (Element propertyElement : propertiesListElement)
                {
                    String propertyName = propertyElement.getAttributeValue (XMLAttributes.NAME.toString ());
                    String propertyValue = propertyElement.getAttributeValue (XMLAttributes.VALUE.toString ());
                    probNet.additionalProperties.put (propertyName, propertyValue);
                }
            }
        }
    }

    /**
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     */
    protected void getAgents (Element root, ProbNet probNet)
    {
        Element xmlAgentsRoot = root.getChild (XMLTags.AGENTS.toString ());
        if (xmlAgentsRoot != null)
        {
            List<Element> xmlAgents = xmlAgentsRoot.getChildren ();
            ArrayList<StringWithProperties> agents = new ArrayList<StringWithProperties> ();
            for (Element agentElement : xmlAgents)
            {
                String agentName = agentElement.getAttributeValue (XMLAttributes.NAME.toString ());
                StringWithProperties agent = new StringWithProperties (agentName);
                AdditionalProperties agentProperties = getAdditionalProperties (agentElement);
                agent.put (agentProperties);
                agents.add (agent);
            }
            probNet.setAgents (agents);
        }
    }

    /**
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     */
    protected void getDecisionCriteria (Element root, ProbNet probNet)
    {
        Element xmlCriteronRoot = root.getChild (XMLTags.DECISION_CRITERIA.toString ());
        if (xmlCriteronRoot != null)
        {
            List<Element> xmlCriterion = xmlCriteronRoot.getChildren ();
            ArrayList<StringWithProperties> criterias = new ArrayList<> ();
            for (Element criterionElement : xmlCriterion)
            {
                String criterionName = criterionElement.getAttributeValue (XMLAttributes.NAME.toString ());
                AdditionalProperties criterionProperties = getAdditionalProperties (criterionElement);
                StringWithProperties decisionCriteria = new StringWithProperties (criterionName);
                if (criterionProperties != null)
                {
                    decisionCriteria.put (criterionProperties);
                }
                criterias.add (decisionCriteria);
                // criterions.put(criterionName, criterionProperties);
            }
            probNet.setDecisionCriteria2 (criterias);
        }
    }

    /**
     * @param agentElement . <code>Element</code>
     * @return <code>AdditionalProperties</code>
     */
    protected AdditionalProperties getAdditionalProperties (Element agentElement)
    {
        AdditionalProperties additionalProperties = null;
        List<Element> propertiesListElement = agentElement.getChildren ();
        if (propertiesListElement != null && propertiesListElement.size () > 0)
        {
            additionalProperties = new AdditionalProperties ();
            for (Element propertyElement : propertiesListElement)
            {
                String propertyName = propertyElement.getAttributeValue (XMLAttributes.NAME.toString ());
                String propertyValue = propertyElement.getAttributeValue (XMLAttributes.VALUE.toString ());
                additionalProperties.put (propertyName, propertyValue);
            }
        }
        return additionalProperties;
    }

    protected List<EvidenceCase> getEvidence (Element root, ProbNet probNet)
    {
        Element xMLEvidence = root.getChild (XMLTags.EVIDENCE.toString ());
        List<EvidenceCase> evidence = new ArrayList<EvidenceCase> ();
        if (xMLEvidence != null)
        {
            try
            {
                List<Element> xmlEvidenceCases = xMLEvidence.getChildren ();
                for (Element xmlEvidenceCase : xmlEvidenceCases)
                {
                    EvidenceCase evidenceCase = new EvidenceCase ();
                    List<Element> xmlFindings = xmlEvidenceCase.getChildren ();
                    for (Element xmlFinding : xmlFindings)
                    {
                        Variable variable;
                        variable = probNet.getVariable (xmlFinding.getAttributeValue ("variable"));
                        Finding finding = null;
                        if (variable.getVariableType () == VariableType.DISCRETIZED
                            || variable.getVariableType () == VariableType.FINITE_STATES)
                        {
                            String stateName = xmlFinding.getAttributeValue ("state");
                            finding = new Finding (variable, variable.getStateIndex (stateName));
                        }
                        else
                        {
                            double numericalValue = Double.parseDouble (xmlFinding.getAttributeValue ("numericalValue"));
                            finding = new Finding (variable, numericalValue);
                        }
                        evidenceCase.addFinding (finding);
                    }
                    evidence.add (evidenceCase);
                }
            }
            catch (Exception e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace ();
            }
        }
        return evidence;
    }

    protected void getAdditionalConstraints (ProbNet probNet, Element xMLProbNet)
    {
        if (parseXMLElement (xMLProbNet, XMLTags.ADDITIONAL_CONSTRAINTS))
        {
        }
    }

    protected boolean parseXMLElement (Element xMLRoot, XMLTags additionalConstraints)
    {
        return false;
    }

    protected NetworkType getNetworkType (Element xMLProbNet)
        throws ParserException
    {
        String sType = xMLProbNet.getAttributeValue (XMLAttributes.TYPE.toString ());
        if (sType == null || sType.isEmpty ())
        {
            throw new ParserException ("No network type found in file");
        }
        NetworkTypeManager networkTypeManager = new NetworkTypeManager ();
        NetworkType networkType = networkTypeManager.getNetworkType (sType);
        if (networkType == null)
        {
            throw new ParserException ("Unknown network type: " + sType);
        }
        return networkType;
    }

    /**
     * @param root. <code>Element</code>
     * @param probNet. <code>ProbNet</code>
     */
    protected ProbNet getConstraints (Element root, ProbNet probNet)
        throws ParserException
    {
        // ProbNet network = null;
        Element xmlConstraintsRoot = root.getChild (XMLTags.ADDITIONAL_CONSTRAINTS.toString ());
        if (xmlConstraintsRoot != null)
        {
            List<Element> xmlConstraints = xmlConstraintsRoot.getChildren ();
            for (Element constraintElement : xmlConstraints)
            {
                String constraintName = constraintElement.getAttributeValue (XMLAttributes.NAME.toString ());
                try
                {
                    probNet.addConstraint ((PNConstraint) Class.forName (constraintName).newInstance ());
                }
                catch (Exception e)
                {
                    throw new ParserException ("Can not create an instance " + "of constraint: "
                                               + constraintName);
                }
            }
        }
        return probNet;
    }

    /**
     * @param root . <code>Element</code>
     */
    protected String getComment (Element root)
    {
        Element xmlComments = root.getChild (XMLTags.COMMENT.toString ());
        if (xmlComments != null)
        {
            String comment = xmlComments.getText ();
            return textToHtml (comment);
        }
        return "";
    }

    /**
     * Reads Nodes:
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     * @throws ParserException
     * @throws DataConversionException
     * @throws Exception
     */
    protected void getVariables (Element root, ProbNet probNet)
        throws ParserException
    {
        Element xmlVariablesRoot = root.getChild (XMLTags.VARIABLES.toString ());
        if (xmlVariablesRoot != null)
        {
            List<Element> xmlVariables = xmlVariablesRoot.getChildren ();
            for (Element variableElement : xmlVariables)
            { // Variables
                VariableType variableType = getXMLVariableType (variableElement);
                NodeType nodeType = getXMLNodeType (variableElement);
                String variableName = variableElement.getAttributeValue (XMLAttributes.NAME.toString ());
                String stringTimeSlice = variableElement.getAttributeValue (XMLAttributes.TIMESLICE.toString ());
                if (stringTimeSlice != null)
                {
                    // This code is to avoid problems with old networks.
                    // TODO: Remove when all the networks has being generated
                    // with the new pgmx writer.
                    if (!(variableName.contains (" [") && variableName.endsWith ("]")))
                    {
                        variableName = variableName + " [" + stringTimeSlice + "]"; // Let
                                                                                    // this
                                                                                    // line
                    }
                    // Until this point
                }
                Variable variable = null;
                // Coordinates
                int x = getXMLXCoordinate (variableElement);
                int y = getXMLYCoordinate (variableElement);
                Double precision = getXMLPrecision (variableElement);
                /*
                 * String purpose = getXMLPurpose( variableElement.getChild(
                 * XMLTags.ADDITIONAL_PROPERTIES.toString())); Double relevance
                 * = getXMLRelevance(variableElement.getChild(
                 * XMLTags.ADDITIONAL_PROPERTIES.toString()));
                 */
                // States & intervals
                State[] states = null;
                if ((nodeType == NodeType.CHANCE) || (nodeType == NodeType.DECISION))
                {
                    if ((variableType == VariableType.FINITE_STATES)
                        || (variableType == VariableType.DISCRETIZED))
                    {
                        Element statesElement = variableElement.getChild (XMLTags.STATES.toString ());
                        if (statesElement != null)
                        { // jlgozalo. 25/10/2009
                            states = getXMLStates (statesElement); // previously
                            // without null control
                        }
                        else
                        {
                            throw new ParserException (
                                                       "States list not found in finite states variable "
                                                               + variableName);
                        }
                    }
                    if (variableType == VariableType.FINITE_STATES)
                    {
                        variable = new Variable (variableName, states);
                    }
                    else
                    {
                        // Common part to CONTINUOUS and DISCRETIZED
                        /*
                         * Element intervalElement = variableElement
                         * .getChild(XMLTags.INTERVAL.toString());
                         */
                        try
                        {
                            if (variableType == VariableType.NUMERIC)
                            {
                                variable = getXMLContinuousVariable (variableElement, variableName);
                            }
                            else
                            { // DISCRETIZED variable. Read sub-intervals
                                Element thresholdsElement = variableElement.getChild (XMLTags.THRESHOLDS.toString ());
                                variable = getXMLDiscretizedVariable (thresholdsElement, states,
                                                                      variableName);
                            }
                        }
                        catch (DataConversionException e)
                        {
                            throw new ParserException ("Data conversion "
                                                       + "problem with variable " + variableName
                                                       + ".");
                        }
                    }
                }
                else
                { // utility only??
                    variable = new Variable (variableName);
                    // decision criteria
                    if (nodeType == NodeType.UTILITY)
                    {
                        Element decisionCriteria = variableElement.getChild (XMLTags.DECISION_CRITERIA.toString ());
                        if (decisionCriteria != null)
                        {
                            for (StringWithProperties criteria : probNet.getDecisionCriteria ())
                            {
                                if (criteria.getString ().equals (decisionCriteria.getAttributeValue (XMLAttributes.NAME.toString ())))
                                {
                                    variable.setDecisionCriteria (criteria);
                                    break;
                                }
                            }
                        }
                    }
                }
                // other additionalProperties
                HashMap<String, String> properties = getProperties (variableElement);
                // comment
                ProbNode probNode = probNet.addVariable (variable, nodeType);
                // always Observed property
                Element alwaysObserved = variableElement.getChild (XMLTags.ALWAYS_OBSERVED.toString ());
                if (alwaysObserved != null)
                {
                    probNode.setAlwaysObserved (true);
                }
                if (properties.get (XMLTags.PURPOSE.toString ()) != null)
                {
                    probNode.setPurpose (properties.get (XMLTags.PURPOSE.toString ()));
                    properties.remove (XMLTags.PURPOSE.toString ());
                }
                // TODO revisar el posible error al convertir un string a número
                if (properties.get (XMLTags.RELEVANCE.toString ()) != null)
                {
                    probNode.setRelevance (Double.valueOf (properties.get (XMLTags.RELEVANCE.toString ())));
                    properties.remove (XMLTags.RELEVANCE.toString ());
                }
                // TODO OOPN start
                if (variableElement.getAttribute (XMLAttributes.IS_INPUT.toString ()) != null)
                {
                    boolean isInput = Boolean.parseBoolean (variableElement.getAttribute (XMLAttributes.IS_INPUT.toString ()).getValue ());
                    probNode.setInput (isInput);
                }
                // TODO OOPN end
                probNode.setComment (getComment (variableElement));
                // with the created probNode, put position (x, y)
                probNode.getNode ().setCoordinateX (x);
                probNode.getNode ().setCoordinateY (y);
                if (precision != null)
                {
                    probNode.getVariable ().setPrecision (precision);
                }
                // probNode.setPurpose(purpose);
                // probNode.setRelevance(relevance);
                if (properties != null)
                {
                    for (String key : new ArrayList<String> (properties.keySet ()))
                    {
                        probNode.additionalProperties.put (key, properties.get (key));
                    }
                }
            }
        }
    }

    protected Double getXMLPrecision (Element variableElement)
    {
        Element precisionElement = variableElement.getChild (XMLTags.PRECISION.toString ());
        Double precision = null;
        if (precisionElement != null)
        {
            String pString = precisionElement.getText ();
            precision = new Double (pString);
        }
        return precision;
    }

    protected String getXMLPurpose (Element aditionalElement)
    {
        if (aditionalElement != null)
        {
            Element purposeElement = aditionalElement.getChild (XMLTags.PURPOSE.toString ());
            if (purposeElement != null)
            {
                return purposeElement.getText ();
            }
            else return "";
        }
        else return "";
    }

    /**
     * @param aditionalElement. <code>Element</code>
     * @return Double
     */
    protected Double getXMLRelevance (Element aditionalElement)
    {
        double relevance = ProbNode.defaultRelevance;
        if (aditionalElement != null)
        {
            Element relevanceElement = aditionalElement.getChild (XMLTags.RELEVANCE.toString ());
            if (relevanceElement != null)
            {
                String relevanceString = relevanceElement.getText ();
                relevance = new Double (relevanceString);
            }
        }
        return relevance;
    }

    /**
     * Reads comments for the node
     * @param variableElement <code>Element</code>
     * @return A <code>HashMap</code> with <code>key = String</code> and
     *         <code>value = Object</code>
     */
    /*
     * @SuppressWarnings("unchecked") protected HashMap<String, String>
     * getComments(Element variableElement) { HashMap<String, String>
     * setOfComments = new HashMap<String, String>(); Element comments =
     * variableElement.getChild(XMLTags.COMMENT.toString()); if (comments !=
     * null) { List<Element> xmlComments = comments.getChildren(); for (Element
     * xmlComment : xmlComments) { // comments String commentKey =
     * xmlComment.getName(); String commentText =
     * textToHtml(xmlComment.getText()); setOfComments.put(commentKey,
     * commentText); } } return setOfComments; }
     */
    protected Variable getXMLUtilityVariable (Element variableElement, String variableName)
    {
        Variable variable = new Variable (variableName);
        return variable;
    }

    /**
     * Reads additionalProperties that have not a clear classification.
     * @param variableElement . <code>Element</code>
     * @return A <code>HashMap</code> with <code>key = String</code> and
     *         <code>value = Object</code>
     */
    protected HashMap<String, String> getProperties (Element variableElement)
    {
        HashMap<String, String> properties = new HashMap<String, String> ();
        Element others = variableElement.getChild (XMLTags.ADDITIONAL_PROPERTIES.toString ());
        if (others != null)
        {
            List<Element> xmlProperties = others.getChildren ();
            for (Element xmlProperty : xmlProperties)
            { // additionalProperties
                String key = xmlProperty.getAttributeValue (XMLAttributes.NAME.toString ());
                String value = xmlProperty.getAttributeValue (XMLAttributes.VALUE.toString ());
                // try to discover the property type (double, boolean...)
                try
                { // try parse double
                    Double.parseDouble (value);
                    properties.put (key, value);
                }
                catch (NumberFormatException nd)
                {
                    try
                    { // try parse int
                        Integer.parseInt (value);
                        properties.put (key, value);
                    }
                    catch (NumberFormatException ni)
                    { // try parse boolean
                        Boolean bTrue = Boolean.parseBoolean (value);
                        boolean bFalse = value.equalsIgnoreCase ("false");
                        if (bTrue || bFalse)
                        {
                            properties.put (key, bTrue.toString ());
                        }
                        else
                        { // Nor double nor integer nor boolean -> String
                            properties.put (key, value);
                        }
                    }
                }
            }
        }
        return properties;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @return variable type. <code>VariableType</code>
     */
    protected VariableType getXMLVariableType (Element variableElement)
    {
        VariableType variableType = null;
        String role = variableElement.getAttributeValue (XMLAttributes.TYPE.toString ());
        if (role.contentEquals (VariableType.FINITE_STATES.toString ()))
        {
            variableType = VariableType.FINITE_STATES;
        }
        else if (role.contentEquals (VariableType.NUMERIC.toString ()))
        {
            variableType = VariableType.NUMERIC;
        }
        else if (role.contentEquals (VariableType.DISCRETIZED.toString ()))
        {
            variableType = VariableType.DISCRETIZED;
        }
        return variableType;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @return node type. <code>NodeType</code>
     */
    protected NodeType getXMLNodeType (Element variableElement)
    {
        NodeType nodeType = null;
        // int i=0;
        String type = variableElement.getAttributeValue (XMLAttributes.ROLE.toString ());
        for (NodeType iNodeType : NodeType.values ())
        {
            if (type.contentEquals (iNodeType.toString ()))
            {
                nodeType = iNodeType;
                break;
            }
        }
        return nodeType;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @return Node X coordinate. <code>int</code>
     */
    protected int getXMLXCoordinate (Element variableElement)
    {
        Element coordinatesElement = variableElement.getChild (XMLTags.COORDINATES.toString ());
        int xCoordinate = 0;
        if (coordinatesElement != null)
        {
            String xString = coordinatesElement.getAttributeValue (XMLAttributes.X.toString ());
            xCoordinate = new Integer (xString);
        }
        return xCoordinate;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @return Node Y coordinate. <code>int</code>
     */
    protected int getXMLYCoordinate (Element variableElement)
    {
        Element coordinatesElement = variableElement.getChild (XMLTags.COORDINATES.toString ());
        int yCoordinate = 0;
        if (coordinatesElement != null)
        {
            String yString = coordinatesElement.getAttributeValue (XMLAttributes.Y.toString ());
            yCoordinate = new Integer (yString);
        }
        return yCoordinate;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @return variable states. <code>String[]</code>
     */
    protected State[] getXMLStates (Element variableElement)
    {
        List<Element> variableStatesElements = variableElement.getChildren ();
        State[] states = new State[variableStatesElements.size ()];
        int i = 0;
        for (Element stateElement : variableStatesElements)
        {
            String stateName = stateElement.getAttributeValue (XMLAttributes.NAME.toString ());
            states[i++] = new State (stateName);
        }
        return states;
    }

    /**
     * @param variableElement . <code>Element</code>
     * @param variableName . <code>String</code>
     * @return A continuous variable. <code>Variable</code>
     */
    protected Variable getXMLContinuousVariable (Element variableElement, String variableName)
        throws DataConversionException
    {
        // Get thresholds
        List<Element> thresholds = null;
        Element thresholdsElement = variableElement.getChild (XMLTags.THRESHOLDS.toString ());
        // @SuppressWarnings("unchecked")
        if (thresholdsElement != null)
        {
            thresholds = thresholdsElement.getChildren (XMLTags.THRESHOLD.toString ());
        }
        boolean leftClosedDefined = false;
        boolean leftClosed = false;
        boolean rightClosedDefined = false;
        boolean rightClosed = false;
        double min = Double.NEGATIVE_INFINITY;
        double max = Double.POSITIVE_INFINITY;
        if ((thresholds != null) && (thresholds.size () > 1))
        {
            Element leftThreshold = thresholds.get (0);
            String minString = leftThreshold.getAttributeValue (XMLAttributes.VALUE.toString ());
            if (minString.contentEquals ("-Infinity"))
            {
                min = Double.NEGATIVE_INFINITY;
                leftClosedDefined = true;
                leftClosed = false;
            }
            else
            {
                min = Double.parseDouble (minString);
            }
            if (!leftClosedDefined)
            {
                String leftClosedString = leftThreshold.getAttributeValue (XMLAttributes.BELONGS_TO.toString ());
                if (leftClosedString != null)
                {
                    if (leftClosedString.contentEquals (XMLValues.LEFT.toString ()))
                    {
                        leftClosed = true;
                    }
                    else if (leftClosedString.contentEquals (XMLValues.RIGHT.toString ()))
                    {
                        leftClosed = false;
                    }
                }
            }
            Element rightThreshold = thresholds.get (1);
            String maxString = rightThreshold.getAttributeValue (XMLAttributes.VALUE.toString ());
            if (maxString.contentEquals ("+Infinity"))
            {
                max = Double.POSITIVE_INFINITY;
                rightClosedDefined = true;
                rightClosed = false;
            }
            else
            {
                max = Double.parseDouble (maxString);
            }
            if (!rightClosedDefined)
            {
                String rightClosedString = rightThreshold.getAttributeValue (XMLAttributes.BELONGS_TO.toString ());
                if (rightClosedString != null)
                {
                    if (rightClosedString.contentEquals (XMLValues.LEFT.toString ()))
                    {
                        rightClosed = true;
                    }
                    else if (rightClosedString.contentEquals (XMLValues.RIGHT.toString ()))
                    {
                        rightClosed = false;
                    }
                }
            }
        }
        double precision = 0.0;
        Element xMLPrecision = variableElement.getChild (XMLTags.PRECISION.toString ());
        if (xMLPrecision != null)
        {
            precision = Double.parseDouble (xMLPrecision.getText ());
        }
        Variable variable = new Variable (variableName, leftClosed, min, max, rightClosed,
                                          precision);
        return variable;
    }

    /**
     * @param states
     * @param variableElement . <code>Element</code>
     * @param variableName . <code>String</code>
     * @return A discretized continuous variable. <code>Variable</code>
     * @throws DataConversionException
     */
    protected Variable getXMLDiscretizedVariable (Element variableElement,
                                                  State[] states,
                                                  String variableName)
        throws DataConversionException
    {
        Variable variable;
        // Continuous part. (continuous interval information is infered from
        // sub-intervals in discretized part (further on)
        if (variableElement != null)
        {
            // double precision = variableElement.getAttribute(
            // XMLTags.PRECISION.toString()).getDoubleValue();
            // Discretized part
            // List<Element> subIntervals = variableElement.getChild(
            // XMLTags.THRESHOLDS.toString()).getChildren();
            List<Element> subIntervals = variableElement.getChildren ();
            int numSubIntervals = subIntervals.size ();
            double[] limits = new double[numSubIntervals];
            boolean[] belongsToLeftSide = new boolean[numSubIntervals];
            int numInterval = 0;
            for (Element subInterval : subIntervals)
            {
                limits[numInterval] = Double.valueOf (subInterval.getAttributeValue (XMLAttributes.VALUE.toString ()));
                if (subInterval.getAttributeValue (XMLAttributes.BELONGS_TO.toString ()).contentEquals ("left")) belongsToLeftSide[numInterval] = true;
                else belongsToLeftSide[numInterval] = false;
                numInterval++;
                // TODO Seguir por aqui leyendo los thresholds
            }
            PartitionedInterval partitionedInterval = new PartitionedInterval (limits,
                                                                               belongsToLeftSide);
            variable = new Variable (variableName, states);
            // partitionedInterval, precision);
            // the order of the next two statement are important
            variable.setVariableType (VariableType.DISCRETIZED);
            variable.setPartitionedInterval (partitionedInterval);
        }
        else variable = new Variable (variableName, states);
        return variable;
    }

    /**
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     * @throws ParserException
     * @throws Exception
     */
    protected void getLinks (Element root, ProbNet probNet)
        throws ParserException
    {
        Element xmlLinksRoot = root.getChild (XMLTags.LINKS.toString ());
        if (xmlLinksRoot != null)
        {
            probNet.getGraph ().makeLinksExplicit (true);
            List<Element> xmlLinks = xmlLinksRoot.getChildren ();
            for (Element xmlLink : xmlLinks)
            {
                // get link information from xmlLink
                List<Element> variablesElement = xmlLink.getChildren (XMLTags.VARIABLE.toString ());
                // TODO get timeSlice when it is implemented
                // for the time being the name contains the time slice
                try
                {
                    Variable variable1 = probNet.getVariable (variablesElement.get (0).getAttributeValue (XMLAttributes.NAME.toString ()));
                    Variable variable2 = probNet.getVariable (variablesElement.get (1).getAttributeValue (XMLAttributes.NAME.toString ()));
                    ProbNode node1 = probNet.getProbNode (variable1);
                    ProbNode node2 = probNet.getProbNode (variable2);
                    boolean directed = xmlLink.getAttribute (XMLAttributes.DIRECTED.toString ()).getBooleanValue ();
                    // create link
                    probNet.addLink (variable1, variable2, directed);
                    // read link restriction potential
                    Element xmlPotential = xmlLink.getChild (XMLTags.POTENTIAL.toString ());
                    if (xmlPotential != null)
                    {
                        Potential potential = getPotential (xmlPotential, probNet,
                                                            new HashMap<String, Node> ());
                        Link link = probNet.getGraph ().getLink (node1.getNode (),
                                                                 node2.getNode (), directed);
                        link.initializesRestrictionsPotential ();
                        link.setRestrictionsPotential (potential);
                    }
                    Element xmlRevelationCondition = xmlLink.getChild (XMLTags.REVELATION_CONDITIONS.toString ());
                    if (xmlRevelationCondition != null)
                    {
                        Link link = probNet.getGraph ().getLink (node1.getNode (),
                                                                 node2.getNode (), directed);
                        getRevelationConditions (xmlRevelationCondition, link);
                    }
                }
                catch (ProbNodeNotFoundException p)
                {
                    throw new ParserException (
                                               "ProbNode not found in PGMXReader.getLinks() getting variable");
                }
                catch (DataConversionException e)
                {
                    throw new ParserException ("Data conversion exception in PGMXReader.getLinks()");
                }
                catch (NodeNotFoundException e)
                {
                    throw new ParserException ("Node not found in PGMXReader.getLinks()");
                }
            }
        }
    }

    protected void getRevelationConditions (Element root, Link link)
        throws ParserException
    {
        ProbNode node = (ProbNode) link.getNode1 ().getObject ();
        Variable var = node.getVariable ();
        List<Element> xmlStates = root.getChildren (XMLTags.STATE.toString ());
        for (Element elementState : xmlStates)
        {
            String stateName = elementState.getAttributeValue (XMLAttributes.NAME.toString ());
            int stateIndex;
            try
            {
                stateIndex = var.getStateIndex (stateName);
                link.addRevealingState (var.getStates ()[stateIndex]);
            }
            catch (InvalidStateException e)
            {
                throw new ParserException ("XMLReader exception in file line: ");
            }
        }
        List<Element> xmlThresholds = root.getChildren (XMLTags.THRESHOLD.toString ());
        if (xmlThresholds.size () > 0)
        {
            for (int i = 0; i < xmlThresholds.size (); i += 2)
            {
                double[] limits = new double[2];
                boolean[] belongsToLeftSide = new boolean[2];
                for (int index = 0; index < 2; index++)
                {
                    Element subInterval = xmlThresholds.get (i + index);
                    limits[index] = Double.valueOf (subInterval.getAttributeValue (XMLAttributes.VALUE.toString ()));
                    if (subInterval.getAttributeValue (XMLAttributes.BELONGS_TO.toString ()).contentEquals ("left")) belongsToLeftSide[index] = true;
                    else belongsToLeftSide[index] = false;
                }
                PartitionedInterval partitionedInterval = new PartitionedInterval (limits,
                                                                                   belongsToLeftSide);
                link.addRevealingInterval (partitionedInterval);
            }
        }
    }

    /**
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     * @throws ParserException
     */
    protected void getPotentials (Element root, ProbNet probNet)
        throws ParserException
    {
        // Pool of names for those potentials declared in this net
        HashMap<String, Node> mapPotentialRefs = new HashMap<String, Node> ();
        Element xmlPotentialsRoot = root.getChild (XMLTags.POTENTIALS.toString ());
        if (xmlPotentialsRoot != null)
        {
            List<Element> xmlPotentials = xmlPotentialsRoot.getChildren ();
            for (Element xmlPotential : xmlPotentials)
            {
                Potential potential = getPotential (xmlPotential, probNet, mapPotentialRefs);
                probNet.addPotential (potential);
            }
        }
    }

    protected ArrayList<Variable> getReferencedVariables (Element xmlPotential, ProbNet probNet)
        throws ParserException
    {
        // get variables
        Element xmlRootVariables = xmlPotential.getChild (XMLTags.VARIABLES.toString ());
        ArrayList<Variable> variables = new ArrayList<Variable> ();
        // List of variables referenced in this potential
        if (xmlRootVariables != null)
        {
            List<Element> xmlVariables = xmlRootVariables.getChildren ();
            int numVariables = xmlVariables.size ();
            for (int i = 0; i < numVariables; i++)
            {
                Element xmlVariable = xmlVariables.get (i);
                String variableName = xmlVariable.getAttributeValue (XMLAttributes.NAME.toString ());
                ProbNode probNode = null;
                try
                {
                    probNode = probNet.getProbNode (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    // TODO Poner línea de error y explicar variable
                    throw new ParserException ("XMLReader exception: Unknown variable "
                                               + variableName);
                }
                if (!variables.contains (probNode.getVariable ()))
                {
                    variables.add (probNode.getVariable ());
                }
            }
        }
        return variables;
    }

    /**
     * @author myebra
     * @param xmlPotential
     * @param probNet
     * @return
     * @throws ParserException
     */
    protected List<TreeADDBranch> getPotentialBranches (Element xmlPotential,
                                                        ProbNet probNet,
                                                        Variable topVariable,
                                                        List<Variable> parentVariables,
                                                        PotentialRole xmlRole,
                                                        Variable utilityVariable)
        throws ParserException
    {
        // get branches
        Element xmlRootBranches = xmlPotential.getChild (XMLTags.BRANCHES.toString ());
        List<TreeADDBranch> branches = new ArrayList<TreeADDBranch> ();
        // List of variables referenced in this potential
        if (xmlRootBranches != null)
        {
            List<Element> xmlBranches = xmlRootBranches.getChildren ();
            int numBranches = xmlBranches.size ();
            if (topVariable.getVariableType () == VariableType.FINITE_STATES
                || topVariable.getVariableType () == VariableType.DISCRETIZED)
            {
                for (int i = 0; i < numBranches; i++)
                {
                    Element xmlbranch = xmlBranches.get (i);
                    List<State> states = getBrancheStates (xmlbranch, topVariable);
                    Element xmlpotential = xmlbranch.getChild (XMLTags.POTENTIAL.toString ());
                    // Pool of names for those potentials declared in this net
                    HashMap<String, Node> mapPotentialRefs = new HashMap<String, Node> ();
                    // variables for nested tree in a branch
                    List<Variable> nestTreeVariables = new ArrayList<Variable> (parentVariables);
                    nestTreeVariables.remove (topVariable);
                    Potential potential = getBranchPotential (xmlpotential, probNet, xmlRole,
                                                              mapPotentialRefs, utilityVariable,
                                                              nestTreeVariables);
                    TreeADDBranch branch = new TreeADDBranch (states, potential, topVariable,
                                                              parentVariables);
                    branches.add (branch);
                }
            }
            else if (topVariable.getVariableType () == VariableType.NUMERIC)
            {
                for (int i = 0; i < numBranches; i++)
                {
                    Element xmlbranch = xmlBranches.get (i);
                    ArrayList<Threshold> thresholds = getThresholds (xmlbranch);
                    Threshold[] limits = {thresholds.get (0), thresholds.get (1)};
                    Element xmlpotential = xmlbranch.getChild (XMLTags.POTENTIAL.toString ());
                    // Pool of names for those potentials declared in this net
                    HashMap<String, Node> mapPotentialRefs = new HashMap<String, Node> ();
                    // variables for nested tree in a branch
                    List<Variable> nestTreeVariables = new ArrayList<Variable> (parentVariables);
                    nestTreeVariables.remove (topVariable);
                    Potential potential = getBranchPotential (xmlpotential, probNet, xmlRole,
                                                              mapPotentialRefs, utilityVariable,
                                                              parentVariables);
                    TreeADDBranch branch = new TreeADDBranch (limits, potential, topVariable,
                                                              parentVariables);
                    branches.add (branch);
                }
            }
        }
        return branches;
    }

    /**
     * @author myebra
     * @param xmlBranch
     * @return
     */
    protected ArrayList<Threshold> getThresholds (Element xmlBranch)
    {
        ArrayList<Threshold> thresholds = new ArrayList<Threshold> ();
        Element xmlRootThresholds = xmlBranch.getChild (XMLTags.THRESHOLDS.toString ());
        if (xmlRootThresholds != null)
        {
            List<Element> xmlThresholds = xmlRootThresholds.getChildren ();
            int numThresholds = xmlThresholds.size ();
            if (numThresholds != 2) try
            {
                throw new ParserException (
                                           "XMLReader exception: A branch can only have two thresholds");
            }
            catch (ParserException e)
            {
                // TODO Auto-generated catch block
                e.printStackTrace ();
            }
            for (int i = 0; i < numThresholds; i++)
            {
                Element xmlThreshold = xmlThresholds.get (i);
                Float value = Float.parseFloat (xmlThreshold.getAttributeValue (XMLAttributes.VALUE.toString ()));
                String belongsTo = xmlThreshold.getAttributeValue (XMLAttributes.BELONGS_TO.toString ());
                boolean belongsToLeft = false;
                if (belongsTo.equals ("left"))
                {
                    belongsToLeft = true;
                }
                else if (belongsTo.equals ("right"))
                {
                    belongsToLeft = false;
                }
                Threshold threshold = new Threshold (value, belongsToLeft);
                thresholds.add (threshold);
            }
        }
        return thresholds;
    }

    /**
     * author mayebra
     * @param xmlBranch
     * @param topVariable
     * @return
     * @throws ParserException
     */
    protected ArrayList<State> getBrancheStates (Element xmlBranch, Variable topVariable)
        throws ParserException
    {
        ArrayList<State> states = new ArrayList<State> ();
        Element xmlRootStates = xmlBranch.getChild (XMLTags.STATES.toString ());
        if (xmlRootStates != null)
        {
            List<Element> xmlStates = xmlRootStates.getChildren ();
            int numStates = xmlStates.size ();
            for (int i = 0; i < numStates; i++)
            {
                Element xmlState = xmlStates.get (i);
                String stateName = xmlState.getAttributeValue (XMLAttributes.NAME.toString ());
                int stateIndex = -1;
                try
                {
                    stateIndex = topVariable.getStateIndex (stateName);
                }
                catch (InvalidStateException e)
                {
                    throw new ParserException ("XMLReader exception: Unknown state name");
                }
                states.add (topVariable.getStates ()[stateIndex]);
            }
        }
        return states;
    }

    /**
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @return
     * @throws ParserException
     */
    protected UniformPotential getUniformPotential (Element xmlPotential,
                                                    ProbNet probNet,
                                                    PotentialRole xmlRole,
                                                    ArrayList<Variable> variables)
        throws ParserException
    {
        Variable utilityVariable = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
            if (xmlUtility != null)
            {
                String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                ProbNode probNode1;
                try
                {
                    probNode1 = probNet.getProbNode (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    // TODO Poner línea de error y explicar variable
                    throw new ParserException ("XMLReader exception in " + "file line: ");
                }
                utilityVariable = probNode1.getVariable ();
            }
        }
        UniformPotential uniformPotential = new UniformPotential (variables, xmlRole);
        if (utilityVariable != null)
        {
            uniformPotential.setUtilityVariable (utilityVariable);
        }
        return uniformPotential;
    }

    protected UniformPotential getUniformPotentialBranch (Element xmlPotential,
                                                          ProbNet probNet,
                                                          PotentialRole xmlRole,
                                                          List<Variable> variables,
                                                          Variable utilityVariable)
        throws ParserException
    {
        // Variable utilityVariable = null;
        UniformPotential uniformPotential = new UniformPotential (variables, xmlRole);
        if (xmlRole == PotentialRole.UTILITY && utilityVariable != null)
        {
            uniformPotential.setUtilityVariable (utilityVariable);
        }
        return uniformPotential;
    }

    protected ProductPotential getProductPotential (Element xmlPotential,
                                                    ProbNet probNet,
                                                    PotentialRole xmlRole,
                                                    List<Variable> variables)
        throws ParserException
    {
        Variable utilityVariable = null;
        ProductPotential productPotential = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
            if (xmlUtility != null)
            {
                String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                ProbNode probNode1;
                try
                {
                    probNode1 = probNet.getProbNode (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    // TODO Poner línea de error y explicar variable
                    throw new ParserException ("XMLReader exception in " + "file line: ");
                }
                utilityVariable = probNode1.getVariable ();
            }
            productPotential = new ProductPotential (variables, xmlRole);
            if (utilityVariable != null)
            {
                productPotential.setUtilityVariable (utilityVariable);
            }
            else
            {
                throw new ParserException ("Reader exception: "
                                           + "error to read variable of product potential ");
            }
        }
        else
        {
            throw new ParserException ("Reader exception: "
                                       + "Product potential for no utility variable ");
        }
        return productPotential;
    }

    protected TablePotential getTablePotential (Element xmlPotential,
                                                ProbNet probNet,
                                                PotentialRole xmlRole,
                                                ArrayList<Variable> variables)
        throws ParserException
    {
        TablePotential tablePotential = null;
        Variable utilityVariable = null;
        switch (xmlRole)
        {
            case UTILITY :
                Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
                if (xmlUtility != null)
                {
                    String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                    ProbNode probNode1;
                    try
                    {
                        probNode1 = probNet.getProbNode (variableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Poner línea de error y explicar variable
                        throw new ParserException ("XMLReader exception in file line: ");
                    }
                    utilityVariable = probNode1.getVariable ();
                }
                else
                {
                    throw new ParserException ("XMLReader exception: Potential role " + "undefined");
                }
            case DECISION :
            case POLICY :
            case CONDITIONAL_PROBABILITY :
                // get table
                Element xmlRootTable = xmlPotential.getChild (XMLTags.VALUES.toString ());
                String[] sValues = xmlRootTable.getTextNormalize ().split (" ");
                double[] table = parseDoubles (sValues);
                // Is this correct? This way, utility tables will have
                // 'CONDITIONAL_PROBABILITY' role too.
                tablePotential = new TablePotential (
                                                     variables,
                                                     PotentialRole.getEnumMember (xmlRole.toString ()),
                                                     table);
                // if (utilityVariable != null){//it may be null if this table
                // potential is a branch potential
                tablePotential.setUtilityVariable (utilityVariable);
                // }
                Element xmlRootUncertainValues = xmlPotential.getChild (XMLTags.UNCERTAIN_VALUES.toString ());
                if (xmlRootUncertainValues != null)
                {
                    tablePotential.setUncertaintyTable (getUncertainValues (xmlRootUncertainValues));
                }
                break;
            case JOINT_PROBABILITY :
                break;
            case LINK_RESTRICTION :
                xmlRootTable = xmlPotential.getChild (XMLTags.VALUES.toString ());
                sValues = xmlRootTable.getTextNormalize ().split (" ");
                table = parseDoubles (sValues);
                // Is this correct? This way, utility tables will have
                // 'CONDITIONAL_PROBABILITY' role too.
                tablePotential = new TablePotential (
                                                     variables,
                                                     PotentialRole.getEnumMember (xmlRole.toString ()),
                                                     table);
                break;
            default :
                // Ignore
                break;
        }
        return tablePotential;
    }

    /**
     * TablePotential branches
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @param utilityVariable
     * @return
     * @throws ParserException
     */
    protected TablePotential getTablePotentialBranch (Element xmlPotential,
                                                      ProbNet probNet,
                                                      PotentialRole xmlRole,
                                                      List<Variable> variables,
                                                      Variable utilityVariable)
        throws ParserException
    {
        TablePotential tablePotential = null;
        // Variable utilityVariable = null;
        switch (xmlRole)
        {
            case UTILITY :
                // no tag for utility variable when is a table potential in a
                // treeADD branch
                // no break common code in conditional probability
            case DECISION :
            case CONDITIONAL_PROBABILITY :
                // get table
                Element xmlRootTable = xmlPotential.getChild (XMLTags.VALUES.toString ());
                String[] sValues = xmlRootTable.getTextNormalize ().split (" ");
                double[] table = parseDoubles (sValues);
                tablePotential = new TablePotential (
                                                     variables,
                                                     PotentialRole.getEnumMember (xmlRole.toString ()),
                                                     table);
                if (xmlRole == PotentialRole.UTILITY && utilityVariable != null)
                {// it
                 // is
                 // null
                 // only
                 // when
                 // it
                 // is
                 // not
                 // utility
                 // role
                    tablePotential.setUtilityVariable (utilityVariable);
                }
                Element xmlRootUncertainValues = xmlPotential.getChild (XMLTags.UNCERTAIN_VALUES.toString ());
                if (xmlRootUncertainValues != null)
                {
                    tablePotential.setUncertaintyTable (getUncertainValues (xmlRootUncertainValues));
                }
                break;
            case JOINT_PROBABILITY :
                break;
            case POLICY :
                break;
            case LINK_RESTRICTION :
                xmlRootTable = xmlPotential.getChild (XMLTags.VALUES.toString ());
                sValues = xmlRootTable.getTextNormalize ().split (" ");
                table = parseDoubles (sValues);
                // Is this correct? This way, utility tables will have
                // 'CONDITIONAL_PROBABILITY' role too.
                tablePotential = new TablePotential (
                                                     variables,
                                                     PotentialRole.getEnumMember (xmlRole.toString ()),
                                                     table);
                break;
            default :
                // Ignore
                break;
        }
        return tablePotential;
    }

    protected UncertainValue[] getUncertainValues (Element xmlRootUncertainTable)
    {
        int valuesSize;
        List<Element> values;
        values = xmlRootUncertainTable.getChildren ();
        valuesSize = values.size ();
        UncertainValue[] uncertainTable = new UncertainValue[valuesSize];
        for (int i = 0; i < valuesSize; i++)
        {
            Element xmlUncertainValue = values.get (i);
            UncertainValue auxUncertainValue = getUncertainValue (xmlUncertainValue);
            uncertainTable[i] = auxUncertainValue;
        }
        return uncertainTable;
    }

    protected UncertainValue getUncertainValue (Element xmlUncertainValue)
    {
        UncertainValue auxUncertainValue;
        String typePDF = xmlUncertainValue.getAttributeValue (XMLAttributes.DISTRIBUTION.toString ());
        if (typePDF != null)
        {
            String namePDF = xmlUncertainValue.getAttributeValue (XMLAttributes.NAME.toString ());
            String arguments = xmlUncertainValue.getTextNormalize ();
            auxUncertainValue = new UncertainValue (TypeProbDensityFunction.valueEnumOf (typePDF),
                                                    arguments, namePDF);
            // auxUncertainValue.splitArgumentsInListOfDouble();
        }
        else
        {
            auxUncertainValue = null;
        }
        return auxUncertainValue;
    }

    /**
     * @param probNet . <code>ProbNet</code>
     * @param xmlPotential . <code>Element</code>
     * @param mapPotentialRefs A <code>HashMap</code> used as cache of names for
     *            the declared potentials of the net.
     * @return <code>Potential</code>
     * @throws ParserException
     */
    protected Potential getPotential (Element xmlPotential,
                                      ProbNet probNet,
                                      HashMap<String, Node> mapPotentialRefs)
        throws ParserException
    {
        Potential potential = null;
        // get type and role of potential
        String sXmlPotentialType = xmlPotential.getAttributeValue (XMLAttributes.TYPE.toString ());
        String sXmlPotentialRole = xmlPotential.getAttributeValue (XMLAttributes.ROLE.toString ());
        PotentialType xmlType = PotentialType.getEnumMember (sXmlPotentialType);
        PotentialRole xmlRole = PotentialRole.getEnumMember (sXmlPotentialRole);
        ArrayList<Variable> variables = getReferencedVariables (xmlPotential, probNet);
        switch (xmlType)
        {
            case UNIFORM :
                potential = getUniformPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case TABLE :
                potential = getTablePotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case TREE_ADD :
                potential = getTreeADDPotential (xmlPotential, probNet, xmlRole, variables,
                                                 mapPotentialRefs);
                break;
            case CYCLE_LENGTH_SHIFT :
                potential = getCycleLengthShiftPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case SAME_AS_PREVIOUS :
                potential = getSameAsPrevious (xmlPotential, probNet, xmlRole, variables);
                break;
            case SUM :
                potential = getSumPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case PRODUCT :
                potential = getProductPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case ICIMODEL :
                potential = getICIPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            case WEIBULL :
                potential = getWeibullPotential (xmlPotential, probNet, xmlRole, variables);
                break;
            default :
                throw new ParserException ("XMLReader exception: Potential type "
                                           + xmlType.toString () + " not supported");
        }
        return potential;
    }

	/**
     * Get Branch potential, the main difference with other potentials in the
     * probNet is that inherit potential role from treeADD parent
     * @param xmlPotential
     * @param probNet
     * @param role
     * @param mapPotentialRefs
     * @return
     * @throws ParserException
     */
    protected Potential getBranchPotential (Element xmlPotential,
                                            ProbNet probNet,
                                            PotentialRole role,
                                            HashMap<String, Node> mapPotentialRefs,
                                            Variable utilityVariable,
                                            List<Variable> parentVariables)
        throws ParserException
    {
        Potential potential = null;
        // get type and role of potential
        String sXmlPotentialType = xmlPotential.getAttributeValue (XMLAttributes.TYPE.toString ());
        PotentialType xmlType = PotentialType.getEnumMember (sXmlPotentialType);
        List<Variable> variables = getReferencedVariables (xmlPotential, probNet);
        switch (xmlType)
        {
            case UNIFORM :
                potential = getUniformPotentialBranch (xmlPotential, probNet, role, variables,
                                                       utilityVariable);
                break;
            case TABLE :
                potential = getTablePotentialBranch (xmlPotential, probNet, role, variables,
                                                     utilityVariable);
                break;
            case TREE_ADD :
                potential = getTreeADDPotentialBranch (xmlPotential, probNet, role,
                                                       parentVariables, mapPotentialRefs,
                                                       utilityVariable);
                break;
            case CYCLE_LENGTH_SHIFT :
                potential = getCycleLengthShiftPotential (xmlPotential, probNet, role, variables);
                break;
            case SAME_AS_PREVIOUS :
                potential = getSameAsPrevious (xmlPotential, probNet, role, variables);
                break;
            case SUM :
                potential = getSumPotential (xmlPotential, probNet, role, variables);
                break;
            case PRODUCT :
                potential = getProductPotential (xmlPotential, probNet, role, variables);
                break;
            case ICIMODEL :
                potential = getICIPotential (xmlPotential, probNet, role, variables);
                break;
            case WEIBULL :
                potential = getWeibullPotential (xmlPotential, probNet, role, variables);
                break;
            default :
                throw new ParserException ("XMLReader exception: Potential type "
                                           + xmlType.toString () + " not supported");
        }
        return potential;
    }

    /*
     * protected TreeADDPotential getTreeADDPotential(Element xmlPotential,
     * ProbNet probNet, PotentialRole xmlRole, ArrayList<Variable> variables,
     * HashMap<String, Node> mapPotentialRefs) throws ParserException {
     * TreeADDPotential treePotential = null; Variable utilityVariable = null;
     * // Read the PotentialRole: innerPotentials of this TreeADD must have the
     * // same PotentialRole PotentialRole treeRole = null; if (xmlRole ==
     * PotentialRole.UTILITY) { treeRole = PotentialRole.UTILITY; } else if
     * (xmlRole == PotentialRole.CONDITIONAL_PROBABILITY) { treeRole =
     * PotentialRole.CONDITIONAL_PROBABILITY; } else { throw new
     * ParserException("XMLReader exception: Potential role " +
     * "not supported insided TreeADD potential"); } switch (xmlRole) { case
     * UTILITY: Element xmlUtility =
     * xmlPotential.getChild(XMLTags.UTILITY_VARIABLE .toString()); /* protected
     * TreeADDPotential getTreeADDPotential(Element xmlPotential, ProbNet
     * probNet, PotentialRole xmlRole, ArrayList<Variable> variables,
     * HashMap<String, Node> mapPotentialRefs) throws ParserException {
     * TreeADDPotential treePotential = null; Variable utilityVariable = null;
     * // Read the PotentialRole: innerPotentials of this TreeADD must have the
     * // same PotentialRole PotentialRole treeRole = null; if (xmlRole ==
     * PotentialRole.UTILITY) { treeRole = PotentialRole.UTILITY; } else if
     * (xmlRole == PotentialRole.CONDITIONAL_PROBABILITY) { treeRole =
     * PotentialRole.CONDITIONAL_PROBABILITY; } else { throw new
     * ParserException("XMLReader exception: Potential role " +
     * "not supported insided TreeADD potential"); } switch (xmlRole) { case
     * UTILITY: Element xmlUtility =
     * xmlPotential.getChild(XMLTags.UTILITY_VARIABLE .toString()); if
     * (xmlUtility != null) { String variableName = xmlUtility
     * .getAttributeValue(XMLAttributes.NAME.toString()); ProbNode probNode1;
     * try { probNode1 = probNet.getProbNode(variableName); } catch
     * (ProbNodeNotFoundException e) { // TODO Poner línea de error y explicar
     * variable throw new ParserException(
     * "XMLReader exception in file line: "); } utilityVariable =
     * probNode1.getVariable(); } // No break added: both cases shared the
     * following code case CONDITIONAL_PROBABILITY: // Temporal graph structure
     * to help in xml reading Graph graph = new Graph();
     * graph.makeLinksExplicit(true); // Recursive reading of tree structure
     * ArrayList<Potential> leaves = new ArrayList<Potential>();
     * readTreeBranch(graph, xmlPotential, probNet, mapPotentialRefs, leaves,
     * treeRole); Variable conditionedVariable = null; // Check leaves for
     * (Potential innerPotential : leaves) { if (!(innerPotential instanceof
     * TablePotential)) { // TODO Poner línea de error y explicar variable throw
     * new ParserException("XMLReader exception: " +
     * "Potential type not supported inside TreeADD " + "potential"); }
     * TablePotential tablePotential = (TablePotential) innerPotential;
     * tablePotential.setUtilityVariable(utilityVariable); if (utilityVariable
     * == null) { // CONDITIONAL_PROBABILITY Potential Variable
     * tablePotentialConditionedVariable = tablePotential .getVariable(0); if
     * (conditionedVariable == null) { // First conditioned variable seen in the
     * tree. conditionedVariable = tablePotentialConditionedVariable; } else if
     * (tablePotentialConditionedVariable != conditionedVariable) { throw new
     * ParserException(
     * "XMLReader exception: different conditioned variable in CONDITIONAL_PROBABILITY Potential: "
     * + tablePotentialConditionedVariable .getName() + "/" +
     * conditionedVariable); } } } // Builds the tree potential from the graph
     * treePotential = new TreeADDPotential(variables, graph, treeRole); if
     * (utilityVariable == null) {
     * treePotential.setConditionedVariable(conditionedVariable); } else {
     * treePotential.setUtilityVariable(utilityVariable); }
     * treePotential.setPotentials(leaves); break; default: throw new
     * ParserException(
     * "XMLReader exception: Potential type not supported in ADD/TREEs"); }
     * return treePotential; }
     */
    /**
     * @author myebra
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @param mapPotentialRefs
     * @return
     * @throws ParserException
     */
    protected TreeADDPotential getTreeADDPotential (Element xmlPotential,
                                                    ProbNet probNet,
                                                    PotentialRole xmlRole,
                                                    ArrayList<Variable> variables,
                                                    HashMap<String, Node> mapPotentialRefs)
        throws ParserException
    {
        TreeADDPotential treePotential = null;
        Variable utilityVariable = null;
        Variable topVariable = null;
        // Read the PotentialRole: innerPotentials of this TreeADD must have the
        // same PotentialRole
        PotentialRole treeRole = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            treeRole = PotentialRole.UTILITY;
        }
        else if (xmlRole == PotentialRole.CONDITIONAL_PROBABILITY)
        {
            treeRole = PotentialRole.CONDITIONAL_PROBABILITY;
        }
        else
        {
            throw new ParserException ("XMLReader exception: Potential role "
                                       + "not supported insided TreeADD potential");
        }
        switch (xmlRole)
        {
            case UTILITY :
                Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
                if (xmlUtility != null)
                {
                    String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                    ProbNode probNode1;
                    try
                    {
                        probNode1 = probNet.getProbNode (variableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Poner línea de error y explicar variable
                        throw new ParserException ("XMLReader exception in file line: ");
                    }
                    utilityVariable = probNode1.getVariable ();
                }
                Element xmlTopVariableUtility = xmlPotential.getChild (XMLTags.TOP_VARIABLE.toString ());
                if (xmlTopVariableUtility != null)
                {
                    String topVariableName = xmlTopVariableUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                    try
                    {
                        topVariable = probNet.getVariable (topVariableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Auto-generated catch block
                        e.printStackTrace ();
                    }
                }
                // Recursive reading of tree structure
                List<TreeADDBranch> branchesUtility = getPotentialBranches (xmlPotential, probNet,
                                                                            topVariable, variables,
                                                                            xmlRole,
                                                                            utilityVariable);
                // Builds the tree potential from the graph
                treePotential = new TreeADDPotential (variables, topVariable, treeRole,
                                                      branchesUtility);
                treePotential.setUtilityVariable (utilityVariable);
                break;
            // No break added: both cases shared the following code
            case CONDITIONAL_PROBABILITY :
                Element xmlTopVariable = xmlPotential.getChild (XMLTags.TOP_VARIABLE.toString ());
                if (xmlTopVariable != null)
                {
                    String topVariableName = xmlTopVariable.getAttributeValue (XMLAttributes.NAME.toString ());
                    try
                    {
                        topVariable = probNet.getVariable (topVariableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Auto-generated catch block
                        e.printStackTrace ();
                    }
                }
                // Recursive reading of tree structure
                List<TreeADDBranch> branches = getPotentialBranches (xmlPotential, probNet,
                                                                     topVariable, variables,
                                                                     xmlRole, utilityVariable);
                // Builds the tree potential from the graph
                treePotential = new TreeADDPotential (variables, topVariable, treeRole, branches);
                break;
            default :
                throw new ParserException (
                                           "XMLReader exception: Potential type not supported in ADD/TREEs");
        }
        return treePotential;
    }

    protected TreeADDPotential getTreeADDPotentialBranch (Element xmlPotential,
                                                          ProbNet probNet,
                                                          PotentialRole xmlRole,
                                                          List<Variable> variables,
                                                          HashMap<String, Node> mapPotentialRefs,
                                                          Variable utilityVariable)
        throws ParserException
    {
        TreeADDPotential treePotential = null;
        // Variable utilityVariable = null;
        Variable topVariable = null;
        // Read the PotentialRole: innerPotentials of this TreeADD must have the
        // same PotentialRole
        PotentialRole treeRole = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            treeRole = PotentialRole.UTILITY;
        }
        else if (xmlRole == PotentialRole.CONDITIONAL_PROBABILITY)
        {
            treeRole = PotentialRole.CONDITIONAL_PROBABILITY;
        }
        else
        {
            throw new ParserException ("XMLReader exception: Potential role "
                                       + "not supported insided TreeADD potential");
        }
        switch (xmlRole)
        {
            case UTILITY :
                Element xmlTopVariableUtility = xmlPotential.getChild (XMLTags.TOP_VARIABLE.toString ());
                if (xmlTopVariableUtility != null)
                {
                    String topVariableName = xmlTopVariableUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                    try
                    {
                        topVariable = probNet.getVariable (topVariableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Auto-generated catch block
                        e.printStackTrace ();
                    }
                }
                // Recursive reading of tree structure
                List<TreeADDBranch> branchesUtility = getPotentialBranches (xmlPotential, probNet,
                                                                            topVariable, variables,
                                                                            xmlRole,
                                                                            utilityVariable);
                // Builds the tree potential from the graph
                treePotential = new TreeADDPotential (variables, topVariable, treeRole,
                                                      branchesUtility);
                treePotential.setUtilityVariable (utilityVariable);
                break;
            // No break added: both cases shared the following code
            case CONDITIONAL_PROBABILITY :
                Element xmlTopVariable = xmlPotential.getChild (XMLTags.TOP_VARIABLE.toString ());
                if (xmlTopVariable != null)
                {
                    String topVariableName = xmlTopVariable.getAttributeValue (XMLAttributes.NAME.toString ());
                    try
                    {
                        topVariable = probNet.getVariable (topVariableName);
                    }
                    catch (ProbNodeNotFoundException e)
                    {
                        // TODO Auto-generated catch block
                        e.printStackTrace ();
                    }
                }
                // Recursive reading of tree structure
                List<TreeADDBranch> branches = getPotentialBranches (xmlPotential, probNet,
                                                                     topVariable, variables,
                                                                     xmlRole, utilityVariable);
                // Builds the tree potential from the graph
                treePotential = new TreeADDPotential (variables, topVariable, treeRole, branches);
                break;
            default :
                throw new ParserException (
                                           "XMLReader exception: Potential type not supported in ADD/TREEs");
        }
        return treePotential;
    }

    /**
     * Creates an instance of ICIPotential given an XML node
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @return
     * @throws ParserException
     */
    protected Potential getICIPotential (Element xmlPotential,
                                         ProbNet probNet,
                                         PotentialRole xmlRole,
                                         List<Variable> variables)
        throws ParserException
    {
        Element xmlModel = xmlPotential.getChild (XMLTags.MODEL.toString ());
        ICIPotential iciPotential = null;
        if (xmlModel.getText ().equals (MaxPotential.class.getAnnotation (RelationPotentialType.class).name ()) || 
                xmlModel.getText ().equals ("GeneralizedMax"))
        {
            iciPotential = new MaxPotential (variables);
        }
        else if (xmlModel.getText ().equals (MinPotential.class.getAnnotation (RelationPotentialType.class).name ())|| 
                xmlModel.getText ().equals ("GeneralizedMin"))
        {
            iciPotential = new MinPotential (variables);
        }
        else if (xmlModel.getText ().equals (TuningPotential.class.getAnnotation (RelationPotentialType.class).name ()))
        {
            iciPotential = new TuningPotential (variables);
        }
        Iterator<Element> itr = (xmlPotential.getChild (XMLTags.SUBPOTENTIALS.toString ()).getChildren ()).iterator ();
        while (itr.hasNext ())
        {
            Element subpotential = itr.next ();
            List<Element> subpotentialVariables = subpotential.getChild (XMLTags.VARIABLES.toString ()).getChildren ();
            double[] values = parseDoubles (subpotential.getChild (XMLTags.VALUES.toString ()).getTextNormalize ().split (" "));
            if (subpotentialVariables.size () > 1)
            {
                String variableName = subpotentialVariables.get (1).getAttribute ("name").getValue ();
                Variable variable = null;
                try
                {
                    variable = probNet.getVariable (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    throw new ParserException ("Wrong variable name: " + variableName);
                }
                iciPotential.setNoisyParameters (variable, values);
            }
            else
            {
                String variableName = subpotentialVariables.get (0).getAttribute ("name").getValue ();
                try
                {
                    probNet.getVariable (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    throw new ParserException ("Wrong variable name: " + variableName);
                }
                iciPotential.setLeakyParameters (values);
            }
        }
        return iciPotential;
    }
    
    /**
     * 
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @return
     */
    private Potential getWeibullPotential(Element xmlPotential, ProbNet probNet,
			PotentialRole xmlRole, List<Variable> variables) {
        WeibullPotential potential = new WeibullPotential (variables, xmlRole);
        Element xmlConstant = xmlPotential.getChild (XMLTags.CONSTANT.toString ());
        double constant = Double.parseDouble (xmlConstant.getAttributeValue ("value"));
        Element xmlRelativeRisk = xmlPotential.getChild ("RelativeRisk");
        double relativeRisk = Double.parseDouble (xmlRelativeRisk.getAttributeValue ("value"));
        Element xmlGammaRisk = xmlPotential.getChild ("Gamma");
        double gamma = Double.parseDouble (xmlGammaRisk.getAttributeValue ("value"));
        List<Double> coefficients = new ArrayList<> ();
        Element xmlCoefficients = xmlPotential.getChild (XMLTags.COEFFICIENTS.toString ());
        String[] coefficientValues = xmlCoefficients.getText ().split (" ");
        for(String coefficient : coefficientValues)
        {
            coefficients.add (Double.parseDouble (coefficient));
        }
        potential.setGamma(gamma);
        potential.setRelativeRisk(relativeRisk);
        potential.setConstant (constant);
        potential.setCoefficients (coefficients);
		return potential;
	}    

    protected Potential getSumPotential (Element xmlPotential,
                                         ProbNet probNet,
                                         PotentialRole xmlRole,
                                         List<Variable> variables)
        throws ParserException
    {
        Variable utilityVariable = null;
        SumPotential sumPotential = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
            if (xmlUtility != null)
            {
                String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                ProbNode probNode1;
                try
                {
                    probNode1 = probNet.getProbNode (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    // TODO Poner línea de error y explicar variable
                    throw new ParserException ("XMLReader exception in " + "file line: ");
                }
                utilityVariable = probNode1.getVariable ();
            }
            sumPotential = new SumPotential (variables, xmlRole);
            if (utilityVariable != null)
            {
                sumPotential.setUtilityVariable (utilityVariable);
            }
            else
            {
                throw new ParserException ("Reader exception: "
                                           + "error to read utility variable of sum potential ");
            }
        }
        else
        {
            throw new ParserException ("Reader exception: "
                                       + "sum potential for no utility variable ");
        }
        return sumPotential;
    }

    protected Potential getSameAsPrevious (Element xmlPotential,
                                           ProbNet probNet,
                                           PotentialRole xmlRole,
                                           List<Variable> variables)
        throws ParserException
    {
        SameAsPrevious sameAsPrevious = null;
        Variable variable = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            Element xmlUtility = xmlPotential.getChild (XMLTags.UTILITY_VARIABLE.toString ());
            if (xmlUtility != null)
            {
                String variableName = xmlUtility.getAttributeValue (XMLAttributes.NAME.toString ());
                ProbNode probNode1;
                try
                {
                    probNode1 = probNet.getProbNode (variableName);
                }
                catch (ProbNodeNotFoundException e)
                {
                    // TODO Poner línea de error y explicar variable
                    throw new ParserException ("XMLReader exception in " + "file line: ");
                }
                variable = probNode1.getVariable ();
            }
        }
        else
        {
            variable = variables.get (0);
        }
        if (variables.get (0).isTemporal ())
        {
            // TODO revisar si el orden en que se cargan los potenciales no
            // afecta
            // a la siguiente línea
            try
            {
                sameAsPrevious = new SameAsPrevious (probNet, variable, 1);
            }
            catch (NodeNotFoundException e)
            {
                // TODO Auto-generated catch block
                throw new ParserException ("XMLReader exception: "
                                           + "the SameAsPrevious potential cannot be created to "
                                           + variables.get (0).getName () + " variable");
            }
        }
        else
        {
            throw new ParserException (
                                       "XMLReader exception: "
                                               + "can not assign a SameAsPrevious potential to static variable");
        }
        return sameAsPrevious;
    }

    /***
     * Gets the
     * <code>CycleLengthShift<code> potential for temporal chance variable
     * @param xmlPotential
     * @param probNet
     * @param xmlRole
     * @param variables
     * @return
     * @throws ParserException
     */
    protected Potential getCycleLengthShiftPotential (Element xmlPotential,
                                                      ProbNet probNet,
                                                      PotentialRole xmlRole,
                                                      List<Variable> variables)
        throws ParserException
    {
        Potential cycleLengthShift = null;
        if (xmlRole == PotentialRole.UTILITY)
        {
            throw new ParserException (
                                       "XMLReader exception: "
                                               + "can not assign a CycleLengthShift potential to utility variable");
        }
        else
        {
            Variable variable = variables.get (0);
            if (variable.isTemporal ())
            {
                cycleLengthShift = new CycleLengthShift (variables);
            }
            else
            {
                throw new ParserException ("XMLReader exception: "
                                           + "can not assign a CycleLengthShif potential: "
                                           + variables + " to a static variable: " + variable);
            }
        }
        return cycleLengthShift;
    }

    /**
     * Recursive reading of a TreeADD potential
     * @param graph
     * @param xmlPotential
     * @param probNet
     * @param mapPotentialRefs
     * @return A <code>Graph</code> <code>Node</code> containing tree structure
     * @throws ParserException
     */
    /*
     * public Node readTreeBranch(Element xmlPotential, ProbNet probNet,
     * HashMap<String, Node> mapPotentialRefs, ArrayList<Potential> leaves,
     * PotentialRole treeRole) throws ParserException { // Check if REF tag is
     * present String sXmlPotentialRef = xmlPotential
     * .getAttributeValue(XMLAttributes.REF.toString()); if (sXmlPotentialRef !=
     * null) { if (mapPotentialRefs.containsKey(sXmlPotentialRef)) { return
     * mapPotentialRefs.get(sXmlPotentialRef); } else { throw new
     * ParserException( "XMLReader exception: label reference not found: " +
     * sXmlPotentialRef); } } // If it's not a referenced potential, we must
     * consider if it's a // labeled potential String sXmlPotentialLabel =
     * xmlPotential .getAttributeValue(XMLAttributes.LABEL.toString()); boolean
     * hasLabel = sXmlPotentialLabel != null && !sXmlPotentialLabel.isEmpty();
     * // Check for duplicated labels if (hasLabel &&
     * mapPotentialRefs.containsKey(sXmlPotentialLabel)) { throw new
     * ParserException( "XMLReader exception: duplicated label definition"); }
     * String sXmlPotentialType = xmlPotential
     * .getAttributeValue(XMLAttributes.TYPE.toString()); PotentialType xmlType
     * = PotentialType.getEnumMember(sXmlPotentialType); if (xmlType ==
     * PotentialType.TABLE) { // get declared variables of the potential (if
     * any) Element xmlRootVariables = xmlPotential.getChild(XMLTags.VARIABLES
     * .toString()); ArrayList<Variable> variables = new ArrayList<Variable>();
     * if (xmlRootVariables != null) { List<Element> xmlVariables =
     * xmlRootVariables.getChildren(); int numVariables = xmlVariables.size();
     * variables = new ArrayList<Variable>(numVariables); for (int i = 0; i <
     * numVariables; i++) { Element xmlVariable = xmlVariables.get(i); String
     * variableName = xmlVariable
     * .getAttributeValue(XMLAttributes.NAME.toString()); ProbNode probNode =
     * null; try { probNode = probNet.getProbNode(variableName); } catch
     * (ProbNodeNotFoundException e) { // TODO Poner línea de error y explicar
     * variable throw new ParserException(
     * "XMLReader exception in file line: "); }
     * variables.add(probNode.getVariable()); } } // get table of values Element
     * xmlRootTable = xmlPotential.getChild(XMLTags.VALUES .toString());
     * String[] sValues = xmlRootTable.getTextNormalize().split(" "); double[]
     * table = parseDoubles(sValues); // Create the potential: it must be a leaf
     * of the TreeADD TablePotential leafPotential = new
     * TablePotential(variables, treeRole, table); Node leafNode = new
     * Node(graph, leafPotential); Element xmlRootUncertainValues = xmlPotential
     * .getChild(XMLTags.UNCERTAIN_VALUES.toString()); if
     * (xmlRootUncertainValues != null) { leafPotential
     * .setUncertainTable(getUncertainValues(xmlRootUncertainValues)); } if
     * (hasLabel) { // The labels are stored into comment property of the
     * potential leafPotential.setComment(sXmlPotentialLabel);
     * mapPotentialRefs.put(sXmlPotentialLabel, leafNode); }
     * leaves.add(leafPotential); return leafNode; } else if (xmlType !=
     * PotentialType.TREE_ADD) { throw new ParserException(
     * "XMLReader exception: Potential type not supported insided TreeADD potential"
     * ); } // Every subtree of the structure must have a TOP_VARIABLE tag
     * Element xmlTopVariable = xmlPotential.getChild(XMLTags.TOP_VARIABLE
     * .toString()); if (xmlTopVariable == null) { throw new ParserException(
     * "XMLReader exception: Potential definition without TopVariable tag"); }
     * // Only variables declared previously are allowed String topVariableName
     * = xmlTopVariable .getAttributeValue(XMLAttributes.NAME.toString());
     * ProbNode probNodeTop = null; try { probNodeTop =
     * probNet.getProbNode(topVariableName); } catch (ProbNodeNotFoundException
     * e) { throw new ParserException("XMLReader exception in file line: "); }
     * // Attach the new node for this variable to the graph structure Variable
     * startVariable = probNodeTop.getVariable(); Node startNode = new
     * Node(graph, startVariable); // get branches Element xmlRootBranches =
     * xmlPotential.getChild(XMLTags.BRANCHES .toString()); if (xmlRootBranches
     * == null) { throw new ParserException(
     * "XMLReader exception: Branches section not found"); } List<Element>
     * xmlBranches = xmlRootBranches.getChildren(); int numBranches =
     * xmlBranches.size(); if (numBranches == 0) { throw new ParserException(
     * "XMLReader exception: malformed branches section"); } // If the variable
     * type is numeric, every branch should be labeled with // an interval if
     * (startVariable.getVariableType() == VariableType.NUMERIC) {
     * readNumericBranches(graph, xmlBranches, startVariable, startNode,
     * probNet, mapPotentialRefs, leaves, treeRole); } else { // In finite
     * states variables, every branch should be labeled with a // set of states
     * readFiniteBranches(graph, xmlBranches, startVariable, startNode, probNet,
     * mapPotentialRefs, leaves, treeRole); } // Store the potential label for
     * reuse in other branches if (hasLabel) {
     * mapPotentialRefs.put(sXmlPotentialLabel, startNode); } // return the node
     * that contains the tree structure return startNode; }
     */
    protected double[] parseDoubles (String[] sValues)
    {
        double[] table = new double[sValues.length];
        int i = 0;
        for (String sValue : sValues)
        {
            table[i++] = Double.parseDouble (sValue);
        }
        return table;
    }

    /**
     * Parses the branching structure of a numeric variable
     * @param graph
     * @param xmlBranches
     * @param startVariable
     * @param startNode
     * @param probNet
     * @param mapPotentialRefs
     * @throws ParserException
     */
    /*
     * @SuppressWarnings("unchecked") protected void readNumericBranches(Graph
     * graph, List<Element> xmlBranches, Variable startVariable, Node startNode,
     * ProbNet probNet, HashMap<String, Node> mapPotentialRefs,
     * ArrayList<Potential> leaves, PotentialRole treeRole) throws
     * ParserException { int numBranches = xmlBranches.size(); // TODO: the last
     * branch may be omitted, acting as an ELSE clause for (int i = 0; i <
     * numBranches; i++) { BranchData branchData = new
     * BranchData(startVariable); // Read next branch from the file Element
     * xmlBranch = xmlBranches.get(i); // get intervals List<Element>
     * xmlIntervals = xmlBranch.getChildren(XMLTags.INTERVAL .toString()); int
     * numIntervals = xmlIntervals.size(); if (numIntervals != 1) { throw new
     * ParserException( "XMLReader exception: malformed INTERVAL section"); } //
     * Reading of declared intervals for (int j = 0; j < numIntervals; j++) {
     * Element xmlInterval = xmlIntervals.get(j); // Each interval muste be
     * limited by two values List<Element> xmlThresholds = xmlInterval
     * .getChildren(XMLTags.THRESHOLD.toString()); int numThresholds =
     * xmlThresholds.size(); if (numThresholds != 2) { throw new
     * ParserException( "XMLReader exception: malformed THRESHOLD section"); }
     * Element leftThreshold = xmlThresholds.get(0); Element rightThreshold =
     * xmlThresholds.get(1); // Read both extreme values String leftValueString
     * = leftThreshold .getAttributeValue(XMLAttributes.VALUE.toString());
     * String rightValueString = rightThreshold
     * .getAttributeValue(XMLAttributes.VALUE.toString()); if (leftValueString
     * == null || rightValueString == null) { throw new ParserException(
     * "XMLReader exception: expected VALUE attribute not found in THRESHOLD section"
     * ); } // Check for definition of special cases double leftValue; if
     * (leftValueString.contentEquals("-Infinity")) { leftValue =
     * Double.NEGATIVE_INFINITY; } else if
     * (leftValueString.contentEquals("+Infinity")) { leftValue =
     * Double.POSITIVE_INFINITY; } else { leftValue =
     * Double.parseDouble(leftValueString); } double rightValue; if
     * (rightValueString.contentEquals("-Infinity")) { rightValue =
     * Double.NEGATIVE_INFINITY; } else if
     * (rightValueString.contentEquals("+Infinity")) { rightValue =
     * Double.POSITIVE_INFINITY; } else { rightValue =
     * Double.parseDouble(rightValueString); } // Read if the extreme points are
     * closed or not String leftBelongsToString = leftThreshold
     * .getAttributeValue(XMLAttributes.BELONGS_TO.toString()); String
     * rightBelongsToString = rightThreshold
     * .getAttributeValue(XMLAttributes.BELONGS_TO.toString()); if
     * (leftBelongsToString == null || rightBelongsToString == null) { throw new
     * ParserException(
     * "XMLReader exception: expected BELONGS_TO attribute not found in THRESHOLD section"
     * ); } boolean leftClosed; if (leftBelongsToString
     * .contentEquals(XMLValues.LEFT.toString())) { leftClosed = false; } else
     * if (leftBelongsToString.contentEquals(XMLValues.RIGHT .toString())) {
     * leftClosed = true; } else { throw new ParserException(
     * "XMLReader exception: unexpected value in BELONGS_TO attribute of THRESHOLD section"
     * ); } boolean rightClosed; if
     * (rightBelongsToString.contentEquals(XMLValues.LEFT .toString())) {
     * rightClosed = true; } else if
     * (rightBelongsToString.contentEquals(XMLValues.RIGHT .toString())) {
     * rightClosed = false; } else { throw new ParserException(
     * "XMLReader exception: unexpected value in BELONGS_TO attribute of THRESHOLD section"
     * ); } // Attach the interval to this branch BranchInterval branchInterval
     * = new BranchInterval(leftValue, rightValue, leftClosed, rightClosed);
     * branchData.add(branchInterval); } // get branch potential Element
     * xmlBranchPotential = xmlBranch.getChild(XMLTags.POTENTIAL .toString());
     * // Recursive parsing of every branch Node branchNode =
     * readTreeBranch(graph, xmlBranchPotential, probNet, mapPotentialRefs,
     * leaves, treeRole); // Append the new 'numeric' branch to the tree new
     * LabelledLink(startNode, branchNode, true, branchData); } }
     */
    /**
     * @param branchData
     * @param xmlBranches
     * @throws ParserException
     */
    /*
     * protected void readFiniteBranches(Graph graph, List<Element> xmlBranches,
     * Variable startVariable, Node startNode, ProbNet probNet, HashMap<String,
     * Node> mapPotentialRefs, ArrayList<Potential> leaves, PotentialRole
     * treeRole) throws ParserException { int numBranches = xmlBranches.size();
     * // TODO: the last branch may be omitted, acting as an ELSE clause for
     * (int i = 0; i < numBranches; i++) { BranchData branchData = new
     * BranchData(startVariable); // Read next branch from the file Element
     * xmlBranch = xmlBranches.get(i); // get states List<Element> xmlStates =
     * null; if (version.contentEquals("0.0.1")) {// Old version xmlStates =
     * xmlBranch.getChildren(XMLTags.STATE.toString()); } else { Element states
     * = xmlBranch.getChild(XMLTags.STATES.toString()); xmlStates =
     * states.getChildren(XMLTags.STATE.toString()); } int numStates =
     * xmlStates.size(); if (numStates == 0) { throw new ParserException(
     * "XMLReader exception: expected STATE section not found in BRANCH section"
     * ); } // Read the set of states that labeled this branch for (int j = 0; j
     * < numStates; j++) { Element xmlState = xmlStates.get(j); String stateName
     * = xmlState .getAttributeValue(XMLAttributes.NAME.toString()); int
     * stateIndex = -1; try { stateIndex =
     * startVariable.getStateIndex(stateName); } catch (InvalidStateException e)
     * { throw new ParserException( "XMLReader exception: Unknown state name");
     * } branchData.add(startVariable.getStates()[stateIndex]); } // get branch
     * potential Element xmlBranchPotential =
     * xmlBranch.getChild(XMLTags.POTENTIAL .toString()); // Recursive parsing
     * of every branch Node branchNode = readTreeBranch(graph,
     * xmlBranchPotential, probNet, mapPotentialRefs, leaves, treeRole); //
     * Append the new 'states' branch to the tree new LabelledLink(startNode,
     * branchNode, true, branchData); } }
     */
/**
	 * transform a text in a HTML string, if possible by a full substitution of
	 * the special characters "SymbolLT" and "SymbolGT" in the equivalent "<" 
	 * and ">"
	 * 
	 * Please, pay attention that the equivalent format "&lt" and "&gt" are not
	 * used here as JDOM is using the character "&" to start a definition of an
	 * entity Ref class, so we need to avoid it.
	 */
    protected String textToHtml (String htmlSection)
    {
        String result = htmlSection;
        result = result.replaceAll ("SymbolLT", "<");
        result = result.replaceAll ("SymbolGT", ">");
        return result;
    }

    // TODO OOPN start
    /**
     * @param netName
     * @param root . <code>Element</code>
     * @param probNet . <code>ProbNet</code>
     * @param classes
     * @throws ParserException
     */
    protected void getOOPN (String netName,
                            Element root,
                            ProbNet probNet,
                            Map<String, ProbNet> classes)
        throws ParserException
    {
        if (probNet instanceof OOPNet)
        {
            OOPNet ooNet = (OOPNet) probNet;
            Element xmlOONRoot = root.getChild (XMLTags.OOPN.toString ());
            if (xmlOONRoot != null)
            {
                LinkedHashMap<String, ProbNet> localClasses = new LinkedHashMap<> ();
                Element xmlClassesRoot = xmlOONRoot.getChild (XMLTags.CLASSES.toString ());
                if (xmlClassesRoot != null)
                {
                    List<Element> xmlClasses = xmlClassesRoot.getChildren ();
                    for (Element xmlClass : xmlClasses)
                    {
                        String name = xmlClass.getAttributeValue ("name");
                        localClasses.put (name, getProbNet (xmlClass, name, localClasses));
                    }
                    ooNet.setClasses (localClasses);
                }
                classes.putAll (localClasses);
                Element xmlInstancesRoot = xmlOONRoot.getChild (XMLTags.INSTANCES.toString ());
                if (xmlInstancesRoot != null)
                {
                    List<Element> xmlInstances = xmlInstancesRoot.getChildren ();
                    for (Element xmlInstance : xmlInstances)
                    {
                        String name = xmlInstance.getAttributeValue ("name");
                        boolean isInput = Boolean.parseBoolean (xmlInstance.getAttributeValue ("isInput"));
                        String folder = new File (netName).getParent ();
                        String className = xmlInstance.getAttributeValue ("class");
                        if (!classes.containsKey (className))
                        {
                            classes.put (className,
                                         loadProbNet (folder + "\\" + className).getProbNet ());
                        }
                        ProbNet classNet = classes.get (className);
                        ArrayList<ProbNode> instanceNodes = new ArrayList<ProbNode> ();
                        // build this list from current node list and classNet
                        for (ProbNode probNode : classNet.getProbNodes ())
                        {
                            try
                            {
                                instanceNodes.add (probNet.getProbNode (name + "."
                                                                        + probNode.getName ()));
                            }
                            catch (ProbNodeNotFoundException e)
                            {
                                throw new ParserException (e.getMessage ());
                            }
                        }
                        Instance instance = new Instance (name, classNet, instanceNodes, isInput);
                        try
                        {
                            ooNet.addInstance (instance);
                        }
                        catch (InstanceAlreadyExistsException ignore)
                        {
                        }
                        if (xmlInstance.getAttributeValue ("arity") != null)
                        {
                            ParameterArity arity = ParameterArity.parseArity (xmlInstance.getAttributeValue ("arity"));
                            instance.setArity (arity);
                        }
                    }
                    Element xmlReferenceLinksRoot = xmlOONRoot.getChild (XMLTags.REFERENCE_LINKS.toString ());
                    if (xmlReferenceLinksRoot != null)
                    {
                        List<Element> xmlReferenceLinks = xmlReferenceLinksRoot.getChildren ();
                        for (Element xmlReferenceLink : xmlReferenceLinks)
                        {
                            String source = xmlReferenceLink.getAttributeValue ("source");
                            String destination = xmlReferenceLink.getAttributeValue ("destination");
                            String type = xmlReferenceLink.getAttributeValue ("type");
                            ReferenceLink link = null;
                            if (type.equalsIgnoreCase ("instance"))
                            {
                                String paramName = xmlReferenceLink.getAttributeValue ("parameter");
                                link = new InstanceReferenceLink (
                                                                  ooNet.getInstances ().get (source),
                                                                  ooNet.getInstances ().get (destination),
                                                                  ooNet.getInstances ().get (destination).getSubInstances ().get (paramName));
                            }
                            else if (type.equalsIgnoreCase ("node"))
                            {
                                try
                                {
                                    link = new NodeReferenceLink (ooNet.getProbNode (source),
                                                                  ooNet.getProbNode (destination));
                                }
                                catch (ProbNodeNotFoundException e)
                                {
                                    e.printStackTrace ();
                                }
                            }
                            ooNet.addReferenceLink (link);
                        }
                    }
                }
            }
        }
    }

    // TODO OOPN end
    /**
     * @param root
     * @param probNet
     * @throws ParserException
     */
    private void getPolicies (Element root, ProbNet probNet)
        throws ParserException
    {
        Element policiesRoot = root.getChild (XMLTags.POLICIES.toString ());
        if (policiesRoot != null)
        {
            List<Element> xmlPotentialPolicies = policiesRoot.getChildren ();
            for (Element xmlPotential : xmlPotentialPolicies)
            {
                HashMap<String, Node> mapPotentialRefs = new HashMap<String, Node> ();
                Potential potential = getPotential (xmlPotential, probNet, mapPotentialRefs);
                probNet.addPotential (potential);
            }
        }
    }
}

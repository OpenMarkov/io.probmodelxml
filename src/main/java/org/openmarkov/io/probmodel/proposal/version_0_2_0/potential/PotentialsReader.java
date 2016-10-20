package org.openmarkov.io.probmodel.proposal.version_0_2_0.potential;

import java.util.ArrayList;
import java.util.List;

import org.jdom2.Element;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
import org.openmarkov.core.model.network.potential.CycleLengthShift;
import org.openmarkov.core.model.network.potential.DeltaPotential;
import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;
import org.openmarkov.core.model.network.potential.ExponentialHazardPotential;
import org.openmarkov.core.model.network.potential.ExponentialPotential;
import org.openmarkov.core.model.network.potential.LinearCombinationPotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.ProductPotential;
import org.openmarkov.core.model.network.potential.SameAsPrevious;
import org.openmarkov.core.model.network.potential.SumPotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.model.network.potential.WeibullHazardPotential;
import org.openmarkov.core.model.network.potential.plugin.PotentialManager;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.ProbNetElement;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

public class PotentialsReader	implements	ProbNetElement, 
											PotentialsReaderServices, 
											PotentialsReaderConnectors {

	// ProbNet Element
	private Element root;
	private ProbNet probNet;
	
	// Agregated readers
	private TablePotentialReader tpReader;
	
	// Constructor
	public PotentialsReader() {
		// Do nothing
	}

	@Override
	public void initialize(Element root, ProbNet probNet) {
		this.root = root;
		this.probNet = probNet;
	}
	
	@Override
	public void setTablePotentialReader(TablePotentialReader tpReader) {
		this.tpReader = tpReader; 
	}

	@Override
	public void getPotentials() {
//    	Element xmlPotentialsRoot = getRootPotentials(root);
//        if (xmlPotentialsRoot != null) {
//            
//        	List<Element> xmlPotentials = getPotentialsElements(xmlPotentialsRoot);
//            for (Element xmlPotential : xmlPotentials) {
//                Potential potential = getPotential(xmlPotential, probNet);
//                probNet.addPotential(potential);
//            }
//        }
        
	}
	
	protected Element getRootPotentials(Element root) {
		return root.getChild(XMLTags.POTENTIALS.toString());
	}
	
    protected List<Element> getPotentialsElements(Element xmlPotentialsRoot) {
    	return xmlPotentialsRoot.getChildren();
	}
    
    protected PotentialRole getPotentialRole(Element xmlPotential) {
    	String xmlPotentialRole = xmlPotential.getAttributeValue(XMLAttributes.ROLE.toString());
        PotentialRole xmlRole = PotentialRole.getEnumMember(xmlPotentialRole);
    	return xmlRole;
    }
    
    protected Potential getPotential(Element xmlPotential, ProbNet probNet)
            throws PGMXParserException {
        PotentialRole xmlRole = getPotentialRole(xmlPotential);
        return getPotential(xmlPotential, probNet, xmlRole);
    }

    /**
     * @param probNet
     *            . <code>ProbNet</code>
     * @param xmlPotential
     *            . <code>Element</code>
     * @param xmlRole
     *            . <code>PotentialRole</code>
     * @return <code>Potential</code>
     * @throws PGMXParserException
     */
    protected Potential getPotential(Element xmlPotential, ProbNet probNet, PotentialRole xmlRole)
            throws PGMXParserException {
        Potential potential = null;
        // get type and role of potential
        String sXmlPotentialType = getStringXMLPotentialType(xmlPotential);
        List<Variable> variables = getReferencedVariables(xmlPotential, probNet);
//        if (sXmlPotentialType.equals(PotentialManager.getPotentialName(TablePotential.class))) {
//            potential = getTablePotential(xmlPotential, probNet, xmlRole, variables);
//        }
//        else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(UniformPotential.class))) {
//            potential = getUniformPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(TreeADDPotential.class))) {
//            potential = getTreeADDPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(CycleLengthShift.class))) {
//            potential = getCycleLengthShiftPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(SameAsPrevious.class))) {
//            potential = getSameAsPrevious(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(SumPotential.class))) {
//            potential = getSumPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(ProductPotential.class))) {
//            potential = getProductPotential(xmlPotential, probNet, xmlRole, variables);
//		} else if (sXmlPotentialType.equals("ICIModel")){
//			potential = getICIPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(WeibullHazardPotential.class))) {
//            potential = getWeibullPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(ExponentialHazardPotential.class))) {
//            potential = getExponentialHazardPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(LinearCombinationPotential.class))
//        		|| PotentialManager.getAlternativeNames(LinearCombinationPotential.class).contains(sXmlPotentialType)) {
//            potential = getLinearRegressionPotential(xmlPotential, probNet, xmlRole, variables);
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(DeltaPotential.class))) {
//            potential = getDeltaPotential(xmlPotential, probNet, xmlRole, variables); 
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(ExponentialPotential.class))) {
//            potential = getExponentialPotential(xmlPotential, probNet, xmlRole, variables); 
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(ConditionalGaussianPotential.class))) {
//            potential = getConditionalGaussianPotential(xmlPotential, probNet, xmlRole, variables); 
//        }else if (sXmlPotentialType.equals(PotentialManager.getPotentialName(DiscretizedCauchyPotential.class))) {
//            potential = getDiscretizedCauchyPotential(xmlPotential, probNet, xmlRole, variables);
//        }
//        else {
//            throw new PGMXParserException("Potential type " + sXmlPotentialType + " not supported", xmlPotential);
//        }
//
//        Variable utilityVariable = null;
//        if (xmlRole == PotentialRole.UTILITY) {
//            Element xmlUtilityVariable = xmlPotential.getChild(XMLTags.UTILITY_VARIABLE.toString());
//            if (xmlUtilityVariable != null) {
//                utilityVariable = getVariable(xmlUtilityVariable, probNet);
//                potential.setUtilityVariable(utilityVariable);
//            }
//        }
//        
//        Element xmlComment = xmlPotential.getChild(XMLTags.COMMENT.toString());
//        if(xmlComment != null)
//        {
//            potential.setComment(xmlComment.getText());
//        }
        return potential;
    }
    
	protected String getStringXMLPotentialType(Element xmlPotential) {
		String sXmlPotentialType = xmlPotential.getAttributeValue(XMLAttributes.TYPE.toString());
		return sXmlPotentialType;
	}
    

	protected List<Variable> getReferencedVariables(Element xmlPotential, ProbNet probNet)
            throws PGMXParserException {
        // get variables
        Element xmlRootVariables = getXMLPotentialVariables(xmlPotential);
        List<Variable> variables = new ArrayList<Variable>();
        // List of variables referenced in this potential
        if (xmlRootVariables != null) {
	        List<Element> xmlVariables = getXMLChildren(xmlRootVariables);
	        int numVariables = xmlVariables.size();
	        for (int i = 0; i < numVariables; i++) {
	            Variable variable = getVariable(xmlVariables.get(i), probNet);
	            if (!variables.contains(variable)) {
	                variables.add(variable);
	            }
	        }
        }

        return variables;
    }

	protected List<Element> getXMLChildren(Element xmlRootVariables) {
		return xmlRootVariables.getChildren();
	}
	
	protected Element getXMLPotentialVariables(Element xmlPotential) {
		return xmlPotential.getChild(XMLTags.VARIABLES.toString());
	}
	
	protected Variable getVariable(Element element, ProbNet probNet)
	        throws PGMXParserException {
	    String variableName = getElementName(element);
	    // strip the name from the time slice for backwards compatibility
	    String timeSlice = element.getAttributeValue(XMLAttributes.TIMESLICE.toString());
	    variableName = variableName.replace(" [" + timeSlice + "]", "");
	    Variable variable = null;
	    try {
	        variable = (timeSlice == null) ? probNet.getVariable(variableName)
	                : probNet.getVariable(variableName, Integer.parseInt(timeSlice));
	    } catch (NodeNotFoundException e) {
	        StringBuilder errorMessage = new StringBuilder();
	        errorMessage.append("Unknown variable name ");
	        errorMessage.append(variableName);
	        if (timeSlice != null) {
	            errorMessage.append(" [" + timeSlice + "]");
	        }
	        throw new PGMXParserException(errorMessage.toString(), element);
	    }
	    return variable;
	}
	
	protected String getElementName(Element element) {
		return element.getAttributeValue(XMLAttributes.NAME.toString());
	}

}

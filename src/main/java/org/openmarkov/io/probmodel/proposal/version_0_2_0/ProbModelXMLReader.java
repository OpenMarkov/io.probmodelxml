package org.openmarkov.io.probmodel.proposal.version_0_2_0;

import java.util.List;

import org.jdom2.Element;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.io.probmodel.exception.PGMXParserException;
import org.openmarkov.io.probmodel.strings.XMLAttributes;

public class ProbModelXMLReader {
    public ProbNetInfo loadProbNetInfo(Element root,String netName) throws PGMXParserException{
    	ProbNet probNet = null;
    	List<EvidenceCase> evidence = null;
    	
//    	version = root.getAttributeValue(XMLAttributes.FORMAT_VERSION.toString());
//        probNet = getProbNet(root, netName);
//        getInferenceOptions(root, probNet);
//        evidence = getEvidence(root, probNet);
//        getPolicies(root, probNet);
//        return new ProbNetInfo(probNet, evidence);
    	
    	return null;
    }
    

}

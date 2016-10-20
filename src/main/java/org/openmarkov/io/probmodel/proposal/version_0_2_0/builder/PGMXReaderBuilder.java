package org.openmarkov.io.probmodel.proposal.version_0_2_0.builder;

import java.io.InputStream;
import java.util.List;

import org.jdom2.Element;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.Reader;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.potential.PotentialsReader;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.potential.TablePotentialReader;
import org.openmarkov.io.probmodel.strings.XMLAttributes;

public class PGMXReaderBuilder implements Reader {

    // Attributes
    protected String version;

    // Constructor: Builder
	public PGMXReaderBuilder() {
		// Create reader elements
		PotentialsReader potentialsReader = new PotentialsReader();
		TablePotentialReader tablePotentialReader = new TablePotentialReader();
		
		// And make connections between elements
		potentialsReader.setTablePotentialReader(tablePotentialReader);
	}
	
	// Reader methods
	@Override
	public ProbNet loadProbNet(Element root, String netName) throws ParserException {
		return loadProbNetInfo(root, netName).getProbNet();
	}

	@Override
	public ProbNet loadProbNet(String netName) throws ParserException {
		return loadProbNetInfo(netName).getProbNet();
	}

	@Override
	public ProbNet loadProbNet(InputStream file, String netName) throws ParserException {
		return loadProbNetInfo(file, netName).getProbNet();
	}

	@Override
	public ProbNetInfo loadProbNetInfo(Element root, String netName) throws ParserException {
    	ProbNet probNet = null;
    	List<EvidenceCase> evidence = null;
    	
    	version = root.getAttributeValue(XMLAttributes.FORMAT_VERSION.toString());
        probNet = getProbNet(root, netName);
        getInferenceOptions(root, probNet);
        evidence = getEvidence(root, probNet);
        getPolicies(root, probNet);
        return new ProbNetInfo(probNet, evidence);
	}
	
	@Override
	public ProbNetInfo loadProbNetInfo(String netName) throws ParserException {
		return null;
	}

	@Override
	public ProbNetInfo loadProbNetInfo(InputStream file, String netName) throws ParserException {
		return null;
	}

	private void getPolicies(Element root, ProbNet probNet) {
		// TODO Auto-generated method stub
		
	}

	private List<EvidenceCase> getEvidence(Element root, ProbNet probNet) {
		// TODO Auto-generated method stub
		return null;
	}

	private void getInferenceOptions(Element root, ProbNet probNet) {
		// TODO Auto-generated method stub
		
	}

	private ProbNet getProbNet(Element root, String netName) {
		// TODO Auto-generated method stub
		return null;
	}

}

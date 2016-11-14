package org.openmarkov.io.probmodel.proposal.version_0_2_0;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;

public class ProbNetElement {

	// Attributes
	protected Element root;
	protected ProbNet probNet;
	
	// Constructor
	public ProbNetElement(Element root, ProbNet probNet) {
		this.root = root;
		this.probNet = probNet;
	}

}

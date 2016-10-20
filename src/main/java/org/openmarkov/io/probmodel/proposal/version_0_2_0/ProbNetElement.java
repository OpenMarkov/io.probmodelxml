package org.openmarkov.io.probmodel.proposal.version_0_2_0;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;

public interface ProbNetElement {

	public void initialize(Element root, ProbNet probNet);

}

package org.openmarkov.io.probmodel.proposal.version_0_2_0.potential;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.ProbNetElement;

public class TablePotentialReader 	implements	ProbNetElement, 
												TablePotentialReaderConnectors,
												TablePotentialReaderServices {

	// ProbNet Element attributes
	private Element root;
	private ProbNet probNet;
	
	// Constructor
	public TablePotentialReader() {
		// Do nothing
	}

	@Override
	public TablePotential getTablePotential(Element root, ProbNet probNet) {
		// Do things related to read
		return null;
	}

	@Override
	public void initialize(Element root, ProbNet probNet) {
		this.root = root;
		this.probNet = probNet;
	}
	
}

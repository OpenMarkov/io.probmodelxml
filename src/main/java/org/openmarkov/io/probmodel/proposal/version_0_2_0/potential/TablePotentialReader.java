package org.openmarkov.io.probmodel.proposal.version_0_2_0.potential;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.io.probmodel.proposal.version_0_2_0.ProbNetElement;

public class TablePotentialReader 	extends 	ProbNetElement 
									implements	TablePotentialReaderConnectors,
												TablePotentialReaderServices {

	// Constructor
	public TablePotentialReader(Element root, ProbNet probNet) {
		super(root, probNet);
	}

	@Override
	public TablePotential getTablePotential(Element root, ProbNet probNet) {
		return null;
	}
	
}

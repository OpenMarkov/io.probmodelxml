package org.openmarkov.io.probmodel.proposal.version_0_2_0.potential;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;

public interface TablePotentialReaderServices {

	public TablePotential getTablePotential(Element root, ProbNet probNet);
	
}

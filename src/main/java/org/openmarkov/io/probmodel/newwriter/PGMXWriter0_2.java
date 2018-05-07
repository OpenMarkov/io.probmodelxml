package org.openmarkov.io.probmodel.newwriter;

import org.jdom2.Element;
import org.openmarkov.core.exception.WriterException;
import org.openmarkov.core.io.ProbNetWriter;
import org.openmarkov.core.io.format.annotation.FormatType;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;

import java.util.List;

/**
 * @author marias
 * @version 1.0
 */
@FormatType(name = "PGMXWriter0_2",  version = "0.2", extension = "pgmx", description = "OpenMarkov.0.2", role = "Writer")
public class PGMXWriter0_2 implements ProbNetWriter {

    // Attributes
    /** The version format */
    protected String formatVersionNumber = "0.2";

    // Constructor
    public PGMXWriter0_2() {
        RootElement rootElement = new RootElement(formatVersionNumber);
        Element root = rootElement.getXMLDescription();

    }

    @Override
    public void writeProbNet(String netName, ProbNet probNet) throws WriterException {

    }

    @Override
    public void writeProbNet(String netName, ProbNet probNet, List<EvidenceCase> evidence) throws WriterException {

    }


}

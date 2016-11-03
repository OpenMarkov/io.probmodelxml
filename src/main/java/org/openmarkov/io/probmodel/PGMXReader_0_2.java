/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.io.probmodel;


import java.io.InputStream;

import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.io.ProbNetInfo;
import org.openmarkov.core.io.ProbNetReader;
import org.openmarkov.core.io.format.annotation.FormatTypeProbModelXML;
//import org.openmarkov.core.model.network.potential.ConditionalGaussianPotential;
//import org.openmarkov.core.model.network.potential.DiscretizedCauchyPotential;

/**
 * @author manuel
 * @author mpalacios Properties object was deprecated for basic
 *         additionalProperties. ProbNet initialization was fixed. Method to get
 *         network comments was added.
 */
@FormatTypeProbModelXML(name = "PGMXReader", version = "0.2", extension = "pgmx", description = "OpenMarkov.0.2", role = "Reader")
public class PGMXReader_0_2 extends PGMXReader implements ProbNetReader {
    // Attributes
    protected String version;

    /**
     * @param netName
     *            = path + network name + extension. <code>String</code>
     * @return The <code>ProbNet</code> read or <code>null</code>
     */
    public ProbNetInfo loadProbNet(String netName)
            throws ParserException {
        
        return super.loadProbNet(netName);
    }

    /**
     * @param netName
     *            = path + network name + extension. <code>String</code>
     * @return The <code>ProbNet</code> read or <code>null</code>
     */
    public ProbNetInfo loadProbNet(InputStream file, String netName)
            throws ParserException {
           	
        return super.loadProbNet(file, netName);
    }

 }
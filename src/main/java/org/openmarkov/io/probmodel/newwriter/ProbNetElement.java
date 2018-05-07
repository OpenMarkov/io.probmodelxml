package org.openmarkov.io.probmodel.newwriter;

import org.jdom2.Element;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.io.probmodel.strings.XMLAttributes;
import org.openmarkov.io.probmodel.strings.XMLTags;

public class ProbNetElement implements XMLDescription {

    // Attributes
    private ProbNet probNet;
    private Element root;

    // Constructor
    public ProbNetElement(ProbNet probNet, Element root) {
        this.probNet = probNet;
        this.root = root;
    }

    @Override
    public Element getXMLDescription() {
        Element probNetElement = new Element(XMLTags.PROB_NET.toString());
        //probNetElement.setAttribute(XMLAttributes.TYPE.toString(), getXMLNetworkType(probNet));

        //getProbNetChildren(probNet, probNetElement);
        root.addContent(probNetElement);
        return root;
    }
}

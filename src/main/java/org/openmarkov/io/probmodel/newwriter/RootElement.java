package org.openmarkov.io.probmodel.newwriter;

import org.jdom2.Element;
import org.openmarkov.io.probmodel.strings.XMLAttributes;

public class RootElement implements XMLDescription {

    private String formatVersionNumber;

    public RootElement(String version) {
        this.formatVersionNumber = version;
    }

    @Override
    public Element getXMLDescription() {
        Element root = new Element("ProbModelXML");
        root.setAttribute(XMLAttributes.FORMAT_VERSION.toString(), formatVersionNumber);
        return root;
    }
}

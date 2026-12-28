package com.xaldon.opendma.xmlrepo.objects;

import java.util.Collections;
import java.util.List;

import org.opendma.api.OdmaObject;
import org.opendma.api.OdmaSearchResult;

public class XmlRepoSearchResult implements OdmaSearchResult {
    
    private List<OdmaObject> result;

    public XmlRepoSearchResult(List<OdmaObject> result) {
        this.result = result;
    }

    @Override
    public Iterable<OdmaObject> getObjects() {
        return Collections.unmodifiableList(result);
    }

    @Override
    public int getSize() {
        return result.size();
    }

}

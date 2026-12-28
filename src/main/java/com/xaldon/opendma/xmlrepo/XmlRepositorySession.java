package com.xaldon.opendma.xmlrepo;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import org.opendma.api.OdmaAssociation;
import org.opendma.api.OdmaClass;
import org.opendma.api.OdmaFolder;
import org.opendma.api.OdmaId;
import org.opendma.api.OdmaObject;
import org.opendma.api.OdmaQName;
import org.opendma.api.OdmaRepository;
import org.opendma.api.OdmaSearchResult;
import org.opendma.api.OdmaSession;
import org.opendma.exceptions.OdmaException;
import org.opendma.exceptions.OdmaObjectNotFoundException;
import org.opendma.exceptions.OdmaQuerySyntaxException;

import com.xaldon.opendma.xmlrepo.objects.XmlRepositoryManager;

public class XmlRepositorySession implements OdmaSession
{

    public final static String URLPREFIX = Adaptor.SYSTEMID+":";
    
    public final static int URLPREFIXLEN = URLPREFIX.length();
    
    protected XmlRepositoryManager repoManager;
    
    protected OdmaId repoId;
    
    protected ArrayList<OdmaId> repoList;
    
    private final List<OdmaQName> supportedQueryLanguages;
    
    protected XmlRepositorySession(Properties info) throws OdmaException
    {
        String filename = info.getProperty("filename");
        String classpathResource = info.getProperty("classpathResource");
        boolean enforceRequired = "true".equalsIgnoreCase(info.getProperty("enforceRequired"));
        try
        {
            InputStream is;
            if(filename != null)
            {
                File file = new File(filename);
                if(!file.exists())
                {
                    throw new OdmaException("File does not exist: "+file.getAbsolutePath());
                }
                is = new FileInputStream(file);
            }
            else if(classpathResource != null)
            {
                is = Adaptor.getResourceAsStream(classpathResource);
            }
            else
            {
                throw new OdmaException("Missinmg `filename` or `classpathResource` session argument for XML Repository");
            }
            try
            {
                repoManager = new XmlRepositoryManager(is, enforceRequired);
            }
            finally
            {
                try
                {
                    is.close();
                } catch (IOException e) { }
            }
        }
        catch(IOException ioe)
        {
            throw new OdmaException("Error reading file: "+filename, ioe);
        }
        repoId = repoManager.getRepoId();
        repoList = new ArrayList<OdmaId>(1);
        repoList.add(repoId);
        ArrayList<OdmaQName> supportedLanguages = new ArrayList<OdmaQName>(2);
        supportedLanguages.add(OdmaSession.QUERY_LANG_FULL_TEXT_SEARCH_EXPRESSION);
        supportedLanguages.add(OdmaSession.QUERY_LANG_OBJECT_SEARCH_EXPRESSION);
        supportedQueryLanguages = Collections.unmodifiableList(supportedLanguages);
    }

    public List<OdmaId> getRepositoryIds()
    {
        return repoList;
    }

    public OdmaRepository getRepository(OdmaId repositoryId) throws OdmaObjectNotFoundException
    {
        if(repoId.equals(repositoryId))
        {
            return repoManager.getRepository();
        }
        throw new OdmaObjectNotFoundException(repositoryId);
    }

    public OdmaObject getObject(OdmaId repositoryId, OdmaId objectId, OdmaQName[] propertyNames) throws OdmaObjectNotFoundException
    {
        if(repoId.equals(repositoryId))
        {
            return repoManager.getObject(objectId);
        }
        throw new OdmaObjectNotFoundException(repositoryId);
    }

    @Override
    public OdmaObject getObjectByPath(OdmaId repositoryId, String path, OdmaQName[] propertyNames) throws OdmaObjectNotFoundException {
        if(path == null || path.length()==0 || !path.startsWith("/")) {
            throw new OdmaObjectNotFoundException("Invalid path: "+path);
        }
        OdmaRepository repo = getRepository(repositoryId);
        OdmaFolder rootFolder = repo.getRootFolder();
        if(rootFolder == null) {
            throw new OdmaObjectNotFoundException("path not found: "+path);
        }
        if(path.equals("/")) {
            return rootFolder;
        }
        path = path.substring(1);
        if(path.endsWith("/")) {
            path = path.substring(0, path.length()-1);
        }
        String[] pathElements = path.split("/");
        OdmaFolder currentFolder = rootFolder;
        for(int i = 0; i < pathElements.length-1; i++) {
            currentFolder = findSubfolderByName(currentFolder, pathElements[i]);
            if(currentFolder == null) {
                throw new OdmaObjectNotFoundException("path not found: "+path);
            }
        }
        OdmaObject result = findSubfolderByName(currentFolder, pathElements[pathElements.length-1]);
        if(result != null) {
            return result;
        }
        result = findIn(currentFolder.getAssociations(), pathElements[pathElements.length-1]);
        if(result == null) {
            throw new OdmaObjectNotFoundException("path not found: "+path);
        }
        return result;
    }
    
    private OdmaFolder findSubfolderByName(OdmaFolder f, String name) {
        for(OdmaFolder subFolderCandidate : f.getSubFolders()) {
            if(subFolderCandidate.getTitle().equals(name)) {
                return subFolderCandidate;
            }
        }
        return null;
    }
    
    private OdmaObject findIn(Iterable<OdmaAssociation> assocs, String name) {
        for(OdmaAssociation assoc : assocs) {
            if(assoc.getName() != null && assoc.getName().equals(name)) {
                return assoc.getContainable();
            }
        }
        return null;
    }

    @Override
    public OdmaClass getType(OdmaId repositoryId, OdmaQName classOrAspectName) throws OdmaObjectNotFoundException {
        if(repoId.equals(repositoryId))
        {
            return repoManager.getType(classOrAspectName);
        }
        throw new OdmaObjectNotFoundException(repositoryId);
    }

    public OdmaSearchResult search(OdmaId repositoryId, OdmaQName queryLanguage, String query) throws OdmaObjectNotFoundException, OdmaQuerySyntaxException
    {
        if(repoId.equals(repositoryId))
        {
            return repoManager.search(queryLanguage, query);
        }
        throw new OdmaObjectNotFoundException(repositoryId);
    }

    @Override
    public List<OdmaQName> getSupportedQueryLanguages()
    {
        return supportedQueryLanguages;
    }

    public void close()
    {
        repoManager = null;
        repoId = null;
        repoList.clear();
    }

}

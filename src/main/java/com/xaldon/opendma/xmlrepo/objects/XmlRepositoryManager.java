package com.xaldon.opendma.xmlrepo.objects;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.FactoryConfigurationError;
import javax.xml.parsers.ParserConfigurationException;

import org.opendma.api.OdmaClass;
import org.opendma.api.OdmaCommonNames;
import org.opendma.api.OdmaContainable;
import org.opendma.api.OdmaContainer;
import org.opendma.api.OdmaContent;
import org.opendma.api.OdmaContentElement;
import org.opendma.api.OdmaDataContentElement;
import org.opendma.api.OdmaDocument;
import org.opendma.api.OdmaGuid;
import org.opendma.api.OdmaId;
import org.opendma.api.OdmaObject;
import org.opendma.api.OdmaProperty;
import org.opendma.api.OdmaPropertyInfo;
import org.opendma.api.OdmaQName;
import org.opendma.api.OdmaRepository;
import org.opendma.api.OdmaSearchResult;
import org.opendma.api.OdmaSession;
import org.opendma.api.OdmaType;
import org.opendma.api.OdmaVersionCollection;
import org.opendma.exceptions.OdmaAccessDeniedException;
import org.opendma.exceptions.OdmaInvalidDataTypeException;
import org.opendma.exceptions.OdmaObjectNotFoundException;
import org.opendma.exceptions.OdmaPropertyNotFoundException;
import org.opendma.exceptions.OdmaQuerySyntaxException;
import org.opendma.exceptions.OdmaRuntimeException;
import org.opendma.impl.OdmaPropertyImpl;
import org.opendma.impl.OdmaProxyFactory;
import org.opendma.impl.core.OdmaStaticClassHierarchy;
import org.opendma.parser.ftse.FtseAnd;
import org.opendma.parser.ftse.FtseExpression;
import org.opendma.parser.ftse.FtseNot;
import org.opendma.parser.ftse.FtseOr;
import org.opendma.parser.ftse.FtseParseException;
import org.opendma.parser.ftse.FtseParser;
import org.opendma.parser.ftse.FtsePhrase;
import org.opendma.parser.ftse.FtseTerm;
import org.opendma.parser.ose.OseAnd;
import org.opendma.parser.ose.OseBetween;
import org.opendma.parser.ose.OseBoolean;
import org.opendma.parser.ose.OseExpression;
import org.opendma.parser.ose.OseNot;
import org.opendma.parser.ose.OseNumber;
import org.opendma.parser.ose.OseOr;
import org.opendma.parser.ose.OseParseException;
import org.opendma.parser.ose.OseParser;
import org.opendma.parser.ose.OsePropertyPredicate;
import org.opendma.parser.ose.OseQuery;
import org.opendma.parser.ose.OseScope;
import org.opendma.parser.ose.OseString;
import org.opendma.parser.ose.OseValue;
import org.opendma.parser.ose.OseValuePredicate;
import org.opendma.parser.ose.OseValuesPredicate;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import com.xaldon.opendma.xmlrepo.exceptions.OdmaXmlRepositoryException;

public class XmlRepositoryManager
{
    
    protected HashMap<OdmaId, OdmaObject> objects = new HashMap<OdmaId, OdmaObject>();
    
    protected HashMap<OdmaQName, OdmaClass> classes = new HashMap<OdmaQName, OdmaClass>();

    protected OdmaId repoId;

    protected OdmaId repoObjId;
    
    protected OdmaRepository repository;
    
    public OdmaId getRepoId()
    {
        return repoId;
    }
    
    public OdmaRepository getRepository()
    {
        return repository;
    }
    
    protected boolean enforceRequired = false;

    public XmlRepositoryManager(InputStream in, boolean enforceRequired) throws OdmaXmlRepositoryException
    {
        this.enforceRequired = enforceRequired;
        Document descriptionDocument;
        try
        {
        	DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        	dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        	dbf.setXIncludeAware(false);
            DocumentBuilder docBuilder = dbf.newDocumentBuilder();
            descriptionDocument = docBuilder.parse(in);
        }
        catch(ParserConfigurationException e)
        {
            throw new OdmaXmlRepositoryException("Error reading input XML file", e);
        }
        catch(FactoryConfigurationError e)
        {
            throw new OdmaXmlRepositoryException("Error reading input XML file", e);
        }
        catch(SAXException e)
        {
            throw new OdmaXmlRepositoryException("Error reading input XML file", e);
        }
        catch(IOException e)
        {
            throw new OdmaXmlRepositoryException("Error reading input XML file", e);
        }
        parseRepository(descriptionDocument.getDocumentElement());
    }

    public XmlRepositoryManager(Element root) throws OdmaXmlRepositoryException
    {
        parseRepository(root);
    }
    
    public static final String ELEMENTNAME_ODMAXMLREPOSITORY = "OdmaXmlRepository";
    
    public static final String ELEMENTNAME_ODMAOBJECT = "OdmaObject";
    
    public static final String ELEMENTNAME_PROPERTY = "Property";
    
    public static final String ELEMENTNAME_VALUE = "Value";
    
    public static final String ATTRIBUTENAME_REPOSITORYID = "repositoryId";
    
    public static final String ATTRIBUTENAME_REPOSITORYOBJECTID = "repositoryObjectId";
    
    public static final String ATTRIBUTENAME_CLASSQUALIFIER_DEPRECATED = "classQualifier";
    
    public static final String ATTRIBUTENAME_CLASSNAMESPACE = "classNamespace";
    
    public static final String ATTRIBUTENAME_CLASSNAME = "className";
    
    public static final String ATTRIBUTENAME_QUALIFIER_DEPRECATED = "qualifier";
    
    public static final String ATTRIBUTENAME_NAMESPACE = "namespace";
    
    public static final String ATTRIBUTENAME_NAME = "name";
    
    public static final String ATTRIBUTENAME_TYPE = "type";
    
    public static final String ATTRIBUTENAME_MULTIVALUE = "multiValue";
    
    protected void parseRepository(Element rootElement) throws OdmaXmlRepositoryException
    {
        // validate element
        if(!rootElement.getNodeName().equals(ELEMENTNAME_ODMAXMLREPOSITORY))
        {
            throw new OdmaXmlRepositoryException("Root element in an OdmaXmlRepository must be "+ELEMENTNAME_ODMAXMLREPOSITORY);
        }
        // get the ID of the contained OdmaRepository object
        String repositoryObjectId = rootElement.getAttribute(ATTRIBUTENAME_REPOSITORYOBJECTID);
        if( (repositoryObjectId==null) || (repositoryObjectId.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every OdmaXmlRepository must have a non-empty repositoryObjectId attribute");
        }
        String repositoryId = rootElement.getAttribute(ATTRIBUTENAME_REPOSITORYID);
        if( (repositoryId==null) || (repositoryId.length()==0) )
        {
            repositoryId = repositoryObjectId;
        }
        repoId = new OdmaId(repositoryId);
        repoObjId = new OdmaId(repositoryObjectId);
        // parse all contained objects
        ArrayList<OdmaXmlObjectData> objectDatas = new ArrayList<OdmaXmlObjectData>();
        NodeList rootChilds = rootElement.getChildNodes();
        for (int i = 0; i < rootChilds.getLength(); i++)
        {
            Node child = rootChilds.item(i);
            if(child.getNodeType() == Node.ELEMENT_NODE)
            {
                if(((Element)child).getTagName().equals(ELEMENTNAME_ODMAOBJECT))
                {
                    objectDatas.add(parseObject((Element)child));
                }
            }
        }
        // build odma objects from object datas
        buildObjects(objectDatas);
    }
    
    protected OdmaStaticClassHierarchy classesHive;
    
    public OdmaStaticClassHierarchy getClassesHieve()
    {
        return classesHive;
    }
    
    public OdmaObject getObject(OdmaId id) throws OdmaObjectNotFoundException
    {
        OdmaObject obj = objects.get(id);
        if(obj == null)
        {
            throw new OdmaObjectNotFoundException(repoId, id);
        }
        return obj;
    }

    public OdmaClass getType(OdmaQName classOrAspectName) throws OdmaObjectNotFoundException {
        OdmaClass clazz = classes.get(classOrAspectName);
        if(clazz == null)
        {
            throw new OdmaObjectNotFoundException("Class or aspect not found: "+classOrAspectName.toString());
        }
        return clazz;
    }
    
    private class ClassPostProcessingData
    {
        protected OdmaClass clazz;
        protected Map<OdmaQName, OdmaProperty> properties;
        public ClassPostProcessingData(OdmaClass clazz, Map<OdmaQName, OdmaProperty> properties)
        {
            super();
            this.clazz = clazz;
            this.properties = properties;
        }
        public OdmaClass getClazz()
        {
            return clazz;
        }
        public Map<OdmaQName, OdmaProperty> getProperties()
        {
            return properties;
        }
    }
    
    @SuppressWarnings("unchecked")
    protected void buildObjects(ArrayList<OdmaXmlObjectData> objectDatas) throws OdmaXmlRepositoryException
    {
        LinkedList<CreatedObject> allCreatedObjects = new LinkedList<CreatedObject>();
        boolean duplicateIdContinue = true;
        boolean hasDuplicateIds = false;
        // add core Odma objects
        try
        {
            // name and display name _can_ be replaced by a repository object defined in XML
            classesHive = new OdmaStaticClassHierarchy("Repository_"+repoObjId.toString(),"XML-based repository "+repoObjId.toString(),repoId,repoObjId) {
                
                @Override
                public boolean getRetrievable(OdmaQName className) {
                    return true;
                }
                
                @Override
                public boolean getSearchable(OdmaQName className) {
                    return true;
                }
                
                @Override
                public boolean getFullTextSearchable(OdmaQName className) {
                    return true;
                }
                
                @Override
                public boolean getFilterable(OdmaQName className, OdmaQName propertyName) {
                    return true;
                }
                
            };
        }
        catch (OdmaInvalidDataTypeException e)
        {
            throw new OdmaRuntimeException("Implementation error",e);
        }
        catch (OdmaAccessDeniedException e)
        {
            throw new OdmaRuntimeException("Implementation error",e);
        }
        objects.putAll(classesHive.getAllObjectsById());
        classes.putAll(classesHive.getAllClassesByName());
        try
        {
            repository = (OdmaRepository)classesHive.getObjectById(repoObjId);
        }
        catch(OdmaObjectNotFoundException e2)
        {
            throw new OdmaRuntimeException("Implementation error",e2);
        }
        // build entire set of classes
        LinkedList<OdmaClass> unevaluatedClassClassesQueue = new LinkedList<OdmaClass>();
        ArrayList<ClassPostProcessingData> buildEffectivePropertiesList = new ArrayList<ClassPostProcessingData>();
        unevaluatedClassClassesQueue.add(classesHive.getClassInfo(OdmaCommonNames.CLASS_CLASS));
        while(unevaluatedClassClassesQueue.size() > 0)
        {
            OdmaClass classClass = unevaluatedClassClassesQueue.removeFirst();
            List<ClassPostProcessingData> classPostProcessing = new ArrayList<ClassPostProcessingData>();
            for(int i = 0; i < objectDatas.size(); i++)
            {
                OdmaXmlObjectData od = (OdmaXmlObjectData)objectDatas.get(i);
                if(od == null)
                    continue;
                boolean isClass = false;
                if(od.getClassName().equals(classClass.getQName()))
                {
                    isClass = true;
                }
                else
                {
                    OdmaProperty propNamespace = od.getProperties().get(OdmaCommonNames.PROPERTY_NAMESPACE);
                    if(propNamespace == null)
                    {
                        // handle xml files containing objects of OpenDMA < 0.7.0
                        propNamespace = od.getProperties().get(new OdmaQName("opendma", "NameQualifier"));
                    }
                    OdmaProperty propName = od.getProperties().get(OdmaCommonNames.PROPERTY_NAME);
                    OdmaProperty propSuperClass = od.getProperties().get(OdmaCommonNames.PROPERTY_SUPERCLASS);
                    if(propSuperClass == null)
                    {
                        // handle xml files containing objects of OpenDMA < 0.7.0
                        propSuperClass = od.getProperties().get(OdmaCommonNames.PROPERTY_PARENT);
                    }
                    if( (propNamespace!=null) && (propName!=null) && (propSuperClass != null) )
                    {
                        try
                        {
                            String namespace = propNamespace.getString();
                            String name = propName.getString();
                            OdmaId parent = propSuperClass.getId();
                            if(od.getClassName().equals(new OdmaQName(namespace,name)) && (parent.equals(classClass.getId())))
                            {
                                isClass = true;
                            }
                        }
                        catch(OdmaInvalidDataTypeException idte)
                        {
                            // just ignore this. this can not be a class.
                            // TODO: is it really possible that there are objects out there that look like a class but are not classes ?!?
                        }
                    }
                }
                if(isClass)
                {
                    OdmaId classId = od.getId();
                    // manually set system controlled properties
                    od.setSystemProperties(classClass, new OdmaGuid(classId,repoId), repository);
                    CreatedObject createdObject = factoryCreateClass(od,classClass);
                    allCreatedObjects.add(createdObject);
                    OdmaClass clazz = (OdmaClass) createdObject.odmaObject;
                    ClassPostProcessingData classPostProcessingData = new ClassPostProcessingData(clazz, od.getProperties());
                    classPostProcessing.add(classPostProcessingData);
                    buildEffectivePropertiesList.add(classPostProcessingData);
                    if(objects.containsKey(classId))
                    {
                        if(duplicateIdContinue)
                        {
                            System.out.println("duplicated id "+classId);
                            hasDuplicateIds = true;
                        }
                        else
                        {
                            throw new OdmaXmlRepositoryException("duplicated id "+classId);
                        }
                    }
                    objects.put(classId,clazz);
                    classes.put(clazz.getQName(),clazz);
                    objectDatas.set(i,null);
                }
            }
            for(ClassPostProcessingData classPostProcessingData : classPostProcessing)
            {
                Map<OdmaQName, OdmaProperty> p = classPostProcessingData.getProperties();
                // resolve parent from ID to instance
                OdmaPropertyImpl superClassProperty = (OdmaPropertyImpl)p.get(OdmaCommonNames.PROPERTY_SUPERCLASS);
                if(superClassProperty == null)
                {
                    // handle xml files containing objects of OpenDMA < 0.7.0
                    superClassProperty = (OdmaPropertyImpl)p.get(OdmaCommonNames.PROPERTY_PARENT);
                }
                if(superClassProperty instanceof UnevaluatedReferenceProperty)
                {
                    OdmaId parentId;
                    try
                    {
                        parentId = superClassProperty.getId();
                    }
                    catch(OdmaInvalidDataTypeException e1)
                    {
                        throw new OdmaXmlRepositoryException("Implementation error",e1);
                    }
                    OdmaClass parent = (OdmaClass)objects.get(parentId);
                    if(parent == null)
                    {
                        // TODO: What if this parentId exists, but is defined in the XML file _after_ this object?
                        throw new OdmaRuntimeException("Invalid parent ("+parentId+") for class "+classPostProcessingData.getClazz().getId());
                    }
                    try
                    {
                        superClassProperty = OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_SUPERCLASS,parent,OdmaType.REFERENCE,false,true);
                        p.put(OdmaCommonNames.PROPERTY_SUPERCLASS,superClassProperty);
                    }
                    catch(OdmaInvalidDataTypeException e)
                    {
                        throw new OdmaRuntimeException("Implementation error",e);
                    }
                }
                // resolve aspects from ID to instance
                OdmaPropertyImpl aspectsProperty = (OdmaPropertyImpl)p.get(OdmaCommonNames.PROPERTY_INCLUDEDASPECTS);
                if(aspectsProperty instanceof UnevaluatedReferenceProperty)
                {
                    List<OdmaId> aspetIds;
                    try
                    {
                        aspetIds = aspectsProperty.getIdList();
                    }
                    catch(OdmaInvalidDataTypeException e1)
                    {
                        throw new OdmaXmlRepositoryException("Implementation error",e1);
                    }
                    LinkedList<OdmaClass> aspects = new LinkedList<OdmaClass>();
                    for(OdmaId aspectId : aspetIds)
                    {
                        OdmaClass aspect = (OdmaClass)objects.get(aspectId);
                        if(aspect == null)
                        {
                            // TODO: What if this parentId exists, but is defined in the XML file _after_ this object?
                            throw new OdmaRuntimeException("Invalid aspect ("+aspectId+") for class "+classPostProcessingData.getClazz().getId());
                        }
                        aspects.add(aspect);
                    }
                    try
                    {
                        aspectsProperty = OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_INCLUDEDASPECTS,aspects,OdmaType.REFERENCE,true,true);
                        p.put(OdmaCommonNames.PROPERTY_INCLUDEDASPECTS,aspectsProperty);
                    }
                    catch(OdmaInvalidDataTypeException e)
                    {
                        throw new OdmaRuntimeException("Implementation error",e);
                    }
                }
                // register at superClass as subclass or as root aspect
                OdmaClass superClass;
                try
                {
                    superClass = (OdmaClass)superClassProperty.getReference();
                }
                catch(OdmaInvalidDataTypeException e)
                {
                    throw new OdmaRuntimeException("Implementation error",e);
                }
                if(superClass != null)
                {
                    classesHive.registerSubClass(superClass.getQName(),classPostProcessingData.getClazz());
                }
                else
                {
                    classesHive.registerRootAspect(classPostProcessingData.getClazz());
                }
                // register as subclass of all aspects
                Iterable<OdmaClass> aspects;
                try
                {
                    aspects = (Iterable<OdmaClass>)aspectsProperty.getReferenceIterable();
                }
                catch(OdmaInvalidDataTypeException e)
                {
                    throw new OdmaRuntimeException("Implementation error",e);
                }
                if(aspects != null)
                {
                    for(OdmaClass aspect : aspects)
                    {
                        classesHive.registerAspectUsage(aspect.getQName(),classPostProcessingData.getClazz());
                    }
                }
                // test if this class extends OdmaClass, so we need to handle all objects of this class as classes
                boolean extendsClassClass = false;
                OdmaClass test = classPostProcessingData.getClazz();
                HashMap<OdmaQName, Boolean> noLoopTest = new HashMap<OdmaQName, Boolean>();
                while(test != null)
                {
                    noLoopTest.put(test.getQName(),Boolean.TRUE);
                    if(test.getQName().equals(OdmaCommonNames.CLASS_CLASS))
                    {
                        extendsClassClass = true;
                    }
                    test = test.getSuperClass();
                    if((test != null)&&(noLoopTest.containsKey(test.getQName())))
                    {
                        throw new OdmaXmlRepositoryException("Loop in class hierarchy of "+classPostProcessingData.getClazz().getQName());
                    }
                }
                if(extendsClassClass)
                {
                    unevaluatedClassClassesQueue.addLast(classPostProcessingData.getClazz());
                }
            }
        }
        
        // build list of non classes
        for(int i = 0; i < objectDatas.size(); i++)
        {
            // get the object data
            OdmaXmlObjectData od = objectDatas.get(i);
            if(od == null)
                continue;
            // resolve class
            OdmaClass cls = classes.get(od.getClassName());
            if(cls == null)
            {
                throw new OdmaXmlRepositoryException("invalid class name "+od.getClassName());
            }
            // get ID
            OdmaId objectId = od.getId();
            // manually set system controlled properties
            od.setSystemProperties(cls, new OdmaGuid(objectId,repoId), repository);
            // test if this is the repository object
            if(objectId.equals(repoObjId))
            {
                classesHive.updateRepositoryObject(od.getProperties());
                objectDatas.set(i,null);
                continue;
            }
            // test for duplicated ID
            if(objects.containsKey(objectId))
            {
                if(duplicateIdContinue)
                {
                    System.out.println("Duplicated ID of object: "+objectId);
                    hasDuplicateIds = true;
                }
                else
                {
                    throw new OdmaXmlRepositoryException("Duplicated ID of object: "+objectId);
                }
            }
            CreatedObject createdObject = factoryCreateObject(od, cls);
            allCreatedObjects.add(createdObject);
            objects.put(objectId,createdObject.odmaObject);
            objectDatas.set(i,null);
        }
        
        if(hasDuplicateIds)
        {
            throw new OdmaXmlRepositoryException("Found multiple duplicate IDs");
        }
        
        // resolve IDs to objects
        for(CreatedObject createdObject : allCreatedObjects)
        {
            createdObject.xmlCoreObject.resolveIds(objects);
        }
        OdmaXmlCoreObject.staticResolveIds(classesHive.getRepositoryObjectProperties(),objects);
        
        // build effective properties
        for(int i = 0; i < buildEffectivePropertiesList.size(); i++)
        {
            ClassPostProcessingData classPostProcessingData = buildEffectivePropertiesList.get(i);
            try
            {
                buildPropertiesForClass(classPostProcessingData);
            }
            catch (OdmaInvalidDataTypeException e)
            {
                throw new OdmaRuntimeException("implementation error",e);
            }
        }
        
        // validate all objects
        for(CreatedObject createdObject : allCreatedObjects)
        {
            createdObject.xmlCoreObject.validateProperties(false,enforceRequired);
        }

    }

    protected void buildPropertiesForClass(ClassPostProcessingData classPostProcessingData) throws OdmaInvalidDataTypeException, OdmaXmlRepositoryException
    {
        HashMap<OdmaQName, OdmaPropertyInfo> uniquePropertyNameMap = new HashMap<OdmaQName, OdmaPropertyInfo>();
        HashMap<OdmaQName, OdmaClass> propertyNameInfoMap = new HashMap<OdmaQName, OdmaClass>();
        // create new enumeration for properties
        ArrayList<OdmaPropertyInfo> props = new ArrayList<OdmaPropertyInfo>();
        // add all properties of the parent
        if(classPostProcessingData.getClazz().getSuperClass() != null)
        {
            Iterable<OdmaPropertyInfo> parentProps = classPostProcessingData.getClazz().getSuperClass().getProperties();
            for(OdmaPropertyInfo pi : parentProps)
            {
                OdmaQName propName = pi.getQName();
                props.add(pi);
                uniquePropertyNameMap.put(propName,pi);
                propertyNameInfoMap.put(propName,classPostProcessingData.getClazz().getSuperClass());
            }
        }
        // add all properties of all aspects
        Iterable<OdmaClass> aspects = classPostProcessingData.getClazz().getIncludedAspects();
        if(aspects != null)
        {
            for(OdmaClass aspect : aspects)
            {
                Iterable<OdmaPropertyInfo> aspectProps = aspect.getProperties();
                for(OdmaPropertyInfo pi : aspectProps)
                {
                    OdmaQName propName = pi.getQName();
                    if(uniquePropertyNameMap.containsKey(propName))
                    {
                        OdmaPropertyInfo parentPi = uniquePropertyNameMap.get(propName);
                        if( (!parentPi.getDataType().equals(pi.getDataType())) || (!parentPi.isMultiValue().equals(pi.isMultiValue())) || ((pi.getDataType() == OdmaType.REFERENCE.getNumericId())&&(!parentPi.getReferenceClass().getQName().equals(pi.getReferenceClass().getQName()))) )
                        {
                            throw new OdmaXmlRepositoryException("The aspect "+aspect.getQName()+" in class "+classPostProcessingData.getClazz().getQName()+" contains the property "+propName+" that has already been inherited previously from "+propertyNameInfoMap.get(propName).getQName());
                        }
                    }
                    else
                    {
                        props.add(pi);
                        uniquePropertyNameMap.put(propName,pi);
                        propertyNameInfoMap.put(propName,aspect);
                    }
                }
            }
        }
        // add all declared properties
        Iterable<OdmaPropertyInfo> declaredProperties = classPostProcessingData.getClazz().getDeclaredProperties();
        if(declaredProperties != null)
        {
            for(OdmaPropertyInfo pi : declaredProperties)
            {
                OdmaQName propName = pi.getQName();
                if(uniquePropertyNameMap.containsKey(propName))
                {
                    throw new OdmaXmlRepositoryException("The class "+classPostProcessingData.getClazz().getQName()+" declares the property "+propName+" that has already been inherited.");
                }
                else
                {
                    props.add(pi);
                    uniquePropertyNameMap.put(propName,pi);
                    propertyNameInfoMap.put(propName,classPostProcessingData.getClazz());
                }
            }
        }
        classPostProcessingData.getProperties().put(OdmaCommonNames.PROPERTY_PROPERTIES,OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_PROPERTIES,props,OdmaType.REFERENCE,true,true));
    }
    
    private class CreatedObject
    {
        public OdmaObject odmaObject;
        public OdmaXmlCoreObject xmlCoreObject;
    }
    
    protected CreatedObject factoryCreateObject(OdmaXmlObjectData od, OdmaClass cls) throws OdmaXmlRepositoryException
    {
        LinkedList<OdmaClass> classAndAspects = new LinkedList<OdmaClass>();
        classAndAspects.add(cls);
        HashSet<OdmaQName> noLoopTest = new HashSet<OdmaQName>();
        OdmaClass test = cls;
        while(test != null) {
            noLoopTest.add(test.getQName());
            for(OdmaClass a : test.getIncludedAspects()) {
                classAndAspects.add(a);
            }
            test = test.getSuperClass();
            if((test != null)&&(noLoopTest.contains(test.getQName()))) {
                throw new OdmaXmlRepositoryException("Loop in class hierarchy of "+cls.getQName());
            }
        }
        HashSet<OdmaQName> opendmaClassesAndAspects = new HashSet<OdmaQName>();
        for(OdmaClass clazz : classAndAspects)
        {
            noLoopTest = new HashSet<OdmaQName>();
            test = clazz;
            while(test != null) {
                noLoopTest.add(test.getQName());
                if(test.getNamespace().equals("opendma"))
                {
                    opendmaClassesAndAspects.add(test.getQName());
                }
                test = test.getSuperClass();
                if((test != null)&&(noLoopTest.contains(test.getQName()))) {
                    throw new OdmaXmlRepositoryException("Loop in class hierarchy of "+clazz.getQName());
                }
            }
        }
        if(opendmaClassesAndAspects.contains(OdmaCommonNames.CLASS_PROPERTYINFO))
        {
            Map<OdmaQName, OdmaProperty> properties = od.getProperties();
            // validate presence of required properties
            if(!properties.containsKey(OdmaCommonNames.PROPERTY_NAME))
            {
                throw new OdmaXmlRepositoryException("Missing property for property info: "+OdmaCommonNames.PROPERTY_NAME);
            }
            if(!properties.containsKey(OdmaCommonNames.PROPERTY_NAMESPACE))
            {
                if(properties.containsKey(new OdmaQName("opendma","NameQualifier")))
                {
                    // handle xml files containing objects of OpenDMA < 0.7.0
                    OdmaProperty old = properties.get(new OdmaQName("opendma","NameQualifier"));
                    try
                    {
                        properties.put(OdmaCommonNames.PROPERTY_NAMESPACE, OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_NAMESPACE,old.getValue(),OdmaType.STRING,old.isMultiValue(),old.isReadOnly()));
                    }
                    catch (OdmaInvalidDataTypeException e)
                    {
                        throw new OdmaXmlRepositoryException("failed converting opendma:NameQualifier to opendma:Namespace", e);
                    }
                }
                else
                {
                    throw new OdmaXmlRepositoryException("Missing property for property info: "+OdmaCommonNames.PROPERTY_NAMESPACE);
                }
            }
        }
        LinkedList<OdmaQName> proxyClasses = new LinkedList<OdmaQName>();
        proxyClasses.addAll(opendmaClassesAndAspects);
        CreatedObject result = new CreatedObject();
        result.xmlCoreObject = new OdmaXmlCoreObject(od.getProperties());
        result.odmaObject = OdmaProxyFactory.createProxy(result.xmlCoreObject, OdmaStaticClassHierarchy.class.getClassLoader(), proxyClasses);
        return result;
    }
    
    protected CreatedObject factoryCreateClass(OdmaXmlObjectData od, OdmaClass cls) throws OdmaXmlRepositoryException
    {
        Map<OdmaQName, OdmaProperty> properties = od.getProperties();
        // validate presence of required properties
        if(!properties.containsKey(OdmaCommonNames.PROPERTY_NAME))
        {
            throw new OdmaXmlRepositoryException("Missing property for class: "+OdmaCommonNames.PROPERTY_NAME);
        }
        if(!properties.containsKey(OdmaCommonNames.PROPERTY_NAMESPACE))
        {
            if(properties.containsKey(new OdmaQName("opendma","NameQualifier")))
            {
                // handle xml files containing objects of OpenDMA < 0.7.0
                OdmaProperty old = properties.get(new OdmaQName("opendma","NameQualifier"));
                try
                {
                    properties.put(OdmaCommonNames.PROPERTY_NAMESPACE, OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_NAMESPACE,old.getValue(),OdmaType.STRING,old.isMultiValue(),old.isReadOnly()));
                }
                catch (OdmaInvalidDataTypeException e)
                {
                    throw new OdmaXmlRepositoryException("failed converting opendma:NameQualifier to opendma:Namespace", e);
                }
            }
            else
            {
                throw new OdmaXmlRepositoryException("Missing property for class: "+OdmaCommonNames.PROPERTY_NAMESPACE);
            }
        }
        OdmaQName qn;
        try
        {
            qn = new OdmaQName(properties.get(OdmaCommonNames.PROPERTY_NAMESPACE).getString(), properties.get(OdmaCommonNames.PROPERTY_NAME).getString());
        }
        catch (OdmaInvalidDataTypeException e)
        {
            throw new OdmaXmlRepositoryException("Invalid data type of NAME or NAMESPACE property for class", e);
        }
        // class hierarchy
        try
        {
            properties.put(OdmaCommonNames.PROPERTY_SUBCLASSES,OdmaPropertyImpl.fromValue(OdmaCommonNames.PROPERTY_SUBCLASSES,classesHive.getSubClasses(qn),OdmaType.REFERENCE,true,true));
        }
        catch(OdmaInvalidDataTypeException e)
        {
            throw new OdmaRuntimeException("Implementation error",e);
        }
        return factoryCreateObject(od, cls);
    }
    
    protected OdmaXmlObjectData parseObject(Element objectElement) throws OdmaXmlRepositoryException
    {
        // get odma class name
        String classNamespace = objectElement.getAttribute(ATTRIBUTENAME_CLASSNAMESPACE);
        if( (classNamespace==null) || (classNamespace.length()==0) )
        {
        	// support xml files created by XML exporter prior to 0.7.0
            classNamespace = objectElement.getAttribute(ATTRIBUTENAME_CLASSQUALIFIER_DEPRECATED);
        }
        String className = objectElement.getAttribute(ATTRIBUTENAME_CLASSNAME);
        if( (classNamespace==null) || (classNamespace.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every OdmaObject element must have a non-empty classNamespace attribute");
        }
        if( (className==null) || (className.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every OdmaObject element must have a non-empty className attribute");
        }
        // parse all properties
        NodeList objectChilds = objectElement.getChildNodes();
        Map<OdmaQName, OdmaProperty> properties = new HashMap<OdmaQName, OdmaProperty>();
        for (int i = 0; i < objectChilds.getLength(); i++)
        {
            Node child = objectChilds.item(i);
            if(child.getNodeType() == Node.ELEMENT_NODE)
            {
                if(((Element)child).getTagName().equals(ELEMENTNAME_PROPERTY))
                {
                    OdmaProperty prop = parseProperty((Element)child);
                    if(properties.containsKey(prop.getName()))
                    {
                        throw new OdmaXmlRepositoryException("Multiple occurance of property: "+prop.getName());
                    }
                    properties.put(prop.getName(),prop);
                }
            }
        }
        return new OdmaXmlObjectData(new OdmaQName(classNamespace,className),properties);
    }
    
    protected OdmaProperty parseProperty(Element propertyElement) throws OdmaXmlRepositoryException
    {
        // get property name and type
        String attrNamespace = propertyElement.getAttribute(ATTRIBUTENAME_NAMESPACE);
        if( (attrNamespace==null) || (attrNamespace.length()==0) )
        {
            // support xml files created by XML exporter prior to 0.7.0
            attrNamespace = propertyElement.getAttribute(ATTRIBUTENAME_QUALIFIER_DEPRECATED);
        }
        String attrName = propertyElement.getAttribute(ATTRIBUTENAME_NAME);
        String attrType = propertyElement.getAttribute(ATTRIBUTENAME_TYPE);
        String attrMultivalue = propertyElement.getAttribute(ATTRIBUTENAME_MULTIVALUE);
        if( (attrNamespace==null) || (attrNamespace.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every Property element must have a non-empty qualifier attribute");
        }
        if( (attrName==null) || (attrName.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every Property element must have a non-empty name attribute");
        }
        if( (attrType==null) || (attrType.length()==0) )
        {
            throw new OdmaXmlRepositoryException("Every Property element must have a non-empty type attribute");
        }
        if("BLOB".equalsIgnoreCase(attrType))
        {
            // support xml files created by XML exporter prior to 0.8.0
            attrType = "BINARY";
        }
        OdmaType dataType;
        try
        {
            dataType = OdmaType.fromString(attrType);
        }
        catch(IllegalArgumentException iae)
        {
            throw new OdmaXmlRepositoryException("The type attribute of every Property must only contain valid data types: `"+attrType+"`");
        }
        // multivalue
        boolean multivalue = false;
        if( (attrMultivalue != null) && (attrMultivalue.length() > 0) )
        {
            if(attrMultivalue.equals("true"))
            {
                multivalue = true;
            }
            else
            {
                if(!attrMultivalue.equals("false"))
                {
                    throw new OdmaXmlRepositoryException("The multivalue attribute of a Property must either contain the value `true` or the value `false`");
                }
            }
        }
        // get values
        LinkedList<Object> values = new LinkedList<Object>();
        NodeList propertyChilds = propertyElement.getChildNodes();
        for (int i = 0; i < propertyChilds.getLength(); i++)
        {
            Node child = propertyChilds.item(i);
            if(child.getNodeType() == Node.ELEMENT_NODE)
            {
                if(((Element)child).getTagName().equals(ELEMENTNAME_VALUE))
                {
                    values.add(parseValue((Element)child,dataType));
                }
            }
        }
        // create property
        if(!multivalue)
        {
            if(values.size()==0)
            {
                try
                {
                    return OdmaPropertyImpl.fromValue(new OdmaQName(attrNamespace,attrName),null,dataType,false,true);
                }
                catch(OdmaInvalidDataTypeException e)
                {
                    throw new OdmaXmlRepositoryException("Implementation error",e);
                }
            }
            else if(values.size()==1)
            {
                try
                {
                    if(dataType == OdmaType.REFERENCE)
                    {
                        return new UnevaluatedReferenceProperty(new OdmaQName(attrNamespace,attrName),values.get(0),false,true);
                    }
                    else
                    {
                        return OdmaPropertyImpl.fromValue(new OdmaQName(attrNamespace,attrName),values.get(0),dataType,false,true);
                    }
                }
                catch(OdmaInvalidDataTypeException e)
                {
                    throw new OdmaXmlRepositoryException("Implementation error",e);
                }
            }
            else
            {
                throw new OdmaXmlRepositoryException("A single valued property must at most contain one value");
            }
        }
        else
        {
            try
            {
                if(dataType == OdmaType.REFERENCE)
                {
                    return new UnevaluatedReferenceProperty(new OdmaQName(attrNamespace,attrName),values,true,true);
                }
                else
                {
                    return OdmaPropertyImpl.fromValue(new OdmaQName(attrNamespace,attrName),Collections.unmodifiableList(values),dataType,true,true);
                }
            }
            catch(OdmaInvalidDataTypeException e)
            {
                throw new OdmaXmlRepositoryException("Implementation error",e);
            }
        }
    }
    
    private static final ThreadLocal<SimpleDateFormat> DATETIME_FORMAT = new ThreadLocal<SimpleDateFormat>() {
        @Override protected SimpleDateFormat initialValue() {
            SimpleDateFormat result = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
            result.setTimeZone(TimeZone.getTimeZone("UTC"));
            result.setLenient(false);
            return result;
        }
    };

    private static final ThreadLocal<SimpleDateFormat> DATETIME_FORMAT_DEPRECATED = new ThreadLocal<SimpleDateFormat>() {
        @Override protected SimpleDateFormat initialValue() {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        }
    };
    
    protected Object parseValue(Element valueElement, OdmaType dataType) throws OdmaXmlRepositoryException
    {
        // Concatenate all text children
        StringBuffer valueSB = new StringBuffer();
        NodeList valueChilds = valueElement.getChildNodes();
        for (int i = 0; i < valueChilds.getLength(); i++)
        {
            Node child = valueChilds.item(i);
            if(child.getNodeType() == Node.TEXT_NODE)
            {
                valueSB.append(child.getNodeValue());
            }
        }
        // convert String to Java object depending on data type
        String s = valueSB.toString();
        switch(dataType)
        {
        case STRING:
            return s;
        case INTEGER:
            try
            {
                return new Integer(Integer.parseInt(s));
            }
            catch(NumberFormatException nfe)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of integer property");
            }
        case SHORT:
            try
            {
                return new Short(Short.parseShort(s));
            }
            catch(NumberFormatException nfe)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of short property");
            }
        case LONG:
            try
            {
                return new Long(Long.parseLong(s));
            }
            catch(NumberFormatException nfe)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of long property");
            }
        case FLOAT:
            try
            {
                return new Float(Float.parseFloat(s));
            }
            catch(NumberFormatException nfe)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of float property");
            }
        case DOUBLE:
            try
            {
                return new Double(Double.parseDouble(s));
            }
            catch(NumberFormatException nfe)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of double property");
            }
        case BOOLEAN:
            if(s.equalsIgnoreCase("true"))
            {
                return Boolean.TRUE;
            }
            else if(s.equalsIgnoreCase("false"))
            {
                return Boolean.FALSE;
            }
            else
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of boolean property");
            }
        case DATETIME:
            try
            {
                try
                {
                    return DATETIME_FORMAT.get().parseObject(s);
                }
                catch(ParseException e)
                {
                    return DATETIME_FORMAT_DEPRECATED.get().parseObject(s);
                }
            }
            catch(ParseException e)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of datetime property");
            }
        case BINARY:
            try
            {
                return Base64Coder.decode(s);
            }
            catch(IllegalArgumentException e)
            {
                throw new OdmaXmlRepositoryException("Invalid contents in value element of blob property");
            }
        case REFERENCE:
            return new OdmaId(s);
        case CONTENT:
            return new OdmaXmlFileContent(s);
        case ID:
            return new OdmaId(s);
        case GUID:
            return new OdmaGuid(new OdmaId(s), this.repoId);
        default:
            throw new OdmaXmlRepositoryException("Implementation error: unknown data type");
        }
    }

    public OdmaSearchResult search(OdmaQName queryLanguage, String query) throws OdmaObjectNotFoundException, OdmaQuerySyntaxException {
        if(OdmaSession.QUERY_LANG_OBJECT_SEARCH_EXPRESSION.equals(queryLanguage)) {
            return new XmlRepoSearchResult(searchOse(query));
        }
        if(OdmaSession.QUERY_LANG_FULL_TEXT_SEARCH_EXPRESSION.equals(queryLanguage)) {
            return new XmlRepoSearchResult(searchFtse(query));
        }
        throw new OdmaQuerySyntaxException("Unsupported query language: "+queryLanguage);
    }

    private List<OdmaObject> searchOse(String query) throws OdmaQuerySyntaxException {
        OseQuery ose;
        try {
            ose = OseParser.parse(query);
        } catch (OseParseException ope) {
            throw new OdmaQuerySyntaxException(ope);
        }
        LinkedList<OdmaObject> result = new LinkedList<OdmaObject>();
        for(OdmaObject obj : objects.values()) {
            if(testIsLatest(obj) && testOse(obj, ose)) {
                result.add(obj);
            }
        }
        return result;
    }

    private boolean testIsLatest(OdmaObject obj) {
        // only Documents have a version series. All other objects are implicitly the "latest" version.
        if(!(obj instanceof OdmaDocument)) {
            return true;
        }
        OdmaDocument doc = (OdmaDocument)obj;
        OdmaVersionCollection vc = doc.getVersionCollection();
        // if this document is not part of a version collection, it is implicitly the "latest" version.
        if(vc == null) {
            return true;
        }
        OdmaDocument latest = vc.getLatest();
        if(latest == null) {
            return true;
        }
        return obj.getId().equals(latest.getId());
    }

    private boolean testOse(OdmaObject obj, OseQuery ose) {
        try {
            if(!obj.instanceOf(OdmaQName.fromString(ose.getClassName()))) {
                return false;
            }
        } catch(Exception e) {
            return false;
        }
        if(ose.getScope() != null && !testOseScope(obj, ose.getScope())) {
            return false;
        }
        if(ose.getFilter() != null && !testOseFilter(obj, ose.getFilter())) {
            return false;
        }
        if(ose.getFulltext() != null && !testFtse(obj, ose.getFulltext())) {
            return false;
        }
        return true;
    }

    private boolean testOseScope(OdmaObject obj, OseScope scope) {
        if(!(obj instanceof OdmaContainable) || scope.getId().trim().isEmpty()) {
            return false;
        }
        OdmaId scopeId = new OdmaId(scope.getId());
        if(!(objects.get(scopeId) instanceof OdmaContainer)) {
            return false;
        }

        OdmaContainable candidate = (OdmaContainable)obj;
        if(!scope.isRecursive()) {
            for(OdmaContainer container : candidate.getContainedIn()) {
                if(scopeId.equals(container.getId())) {
                    return true;
                }
            }
            return false;
        }

        HashSet<OdmaId> visited = new HashSet<OdmaId>();
        visited.add(candidate.getId());
        ArrayDeque<OdmaContainable> pending = new ArrayDeque<OdmaContainable>();
        pending.add(candidate);
        while(!pending.isEmpty()) {
            for(OdmaContainer container : pending.removeFirst().getContainedIn()) {
                OdmaId containerId = container.getId();
                if(!visited.add(containerId)) {
                    continue;
                }
                if(scopeId.equals(containerId)) {
                    return true;
                }
                if(container instanceof OdmaContainable) {
                    pending.addLast((OdmaContainable)container);
                }
            }
        }
        return false;
    }

    private boolean testOseFilter(OdmaObject obj, OseExpression filter) {
        if(filter instanceof OseAnd) {
            for(OseExpression arg : ((OseAnd)filter).getArgs()) {
                if(!testOseFilter(obj, arg)) {
                    return false;
                }
            }
            return true;
        }
        if(filter instanceof OseOr) {
            for(OseExpression arg : ((OseOr)filter).getArgs()) {
                if(testOseFilter(obj, arg)) {
                    return true;
                }
            }
            return false;
        }
        if(filter instanceof OseNot) {
            return !testOseFilter(obj, ((OseNot)filter).getArg());
        }
        try {
            if(filter instanceof OsePropertyPredicate) {
                OsePropertyPredicate predicate = (OsePropertyPredicate)filter;
                OdmaProperty property = obj.getProperty(OdmaQName.fromString(predicate.getProperty()));
                if(!supportsOsePredicate(property, predicate.getOp())) {
                    return false;
                }
                if("isNull".equals(predicate.getOp())) {
                    return property.getValue() == null;
                }
                return !((Iterable<?>)property.getValue()).iterator().hasNext();
            }
            if(filter instanceof OseValuePredicate) {
                OseValuePredicate predicate = (OseValuePredicate)filter;
                OdmaProperty property = obj.getProperty(OdmaQName.fromString(predicate.getProperty()));
                if(!supportsOsePredicate(property, predicate.getOp())) {
                    return false;
                }
                if("hasValue".equals(predicate.getOp())) {
                    return testOseMembership(property, Collections.singletonList(predicate.getValue()));
                }
                return testOseComparison(normalizeOseValue(property.getValue()),
                        property.getType(), predicate.getValue(), predicate.getOp());
            }
            if(filter instanceof OseValuesPredicate) {
                OseValuesPredicate predicate = (OseValuesPredicate)filter;
                OdmaProperty property = obj.getProperty(OdmaQName.fromString(predicate.getProperty()));
                return supportsOsePredicate(property, predicate.getOp())
                        && testOseMembership(property, predicate.getValues());
            }
            if(filter instanceof OseBetween) {
                OseBetween between = (OseBetween)filter;
                OdmaProperty property = obj.getProperty(OdmaQName.fromString(between.getProperty()));
                if(!supportsOsePredicate(property, "between")) {
                    return false;
                }
                Object value = normalizeOseValue(property.getValue());
                return testOseComparison(value, property.getType(), between.getLower(), "ge")
                        && testOseComparison(value, property.getType(), between.getUpper(), "le");
            }
        } catch(OdmaPropertyNotFoundException | ArithmeticException | NumberFormatException | DateTimeParseException e) {
            // An absent property or a literal incompatible with this object's property cannot match.
            return false;
        }
        return false;
    }

    private boolean supportsOsePredicate(OdmaProperty property, String op) {
        OdmaType type = property.getType();
        if(type == OdmaType.GUID) {
            return false;
        }
        boolean multiValue = property.isMultiValue();
        switch(op) {
        case "isNull":
            return !multiValue;
        case "isEmpty":
            return multiValue;
        case "eq":
        case "in":
            return !multiValue && (supportsOseOrdering(type) || type == OdmaType.BOOLEAN || type == OdmaType.REFERENCE);
        case "lt":
        case "le":
        case "gt":
        case "ge":
        case "between":
            return !multiValue && supportsOseOrdering(type);
        case "hasValue":
        case "hasAny":
            return multiValue && (supportsOseOrdering(type) || type == OdmaType.BOOLEAN || type == OdmaType.REFERENCE);
        default:
            return false;
        }
    }

    private boolean supportsOseOrdering(OdmaType type) {
        switch(type) {
        case STRING:
        // The Java API wraps OpenDMA string IDs.
        case ID:
        case SHORT:
        case INTEGER:
        case LONG:
        case FLOAT:
        case DOUBLE:
        case DATETIME:
            return true;
        default:
            return false;
        }
    }

    private boolean testOseMembership(OdmaProperty property, List<OseValue> literals) {
        HashSet<Object> expected = new HashSet<Object>();
        for(OseValue literal : literals) {
            Object value = convertOseLiteral(property.getType(), literal);
            if(value == null) {
                return false;
            }
            expected.add(value);
        }
        if(!property.isMultiValue()) {
            return expected.contains(normalizeOseValue(property.getValue()));
        }
        for(Object value : (Iterable<?>)property.getValue()) {
            if(expected.contains(normalizeOseValue(value))) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private boolean testOseComparison(Object actual, OdmaType type, OseValue literal, String op) {
        if(actual == null) {
            return false;
        }
        Object expected = convertOseLiteral(type, literal);
        if(expected == null) {
            return false;
        }
        if("eq".equals(op)) {
            return actual.equals(expected);
        }
        // The literal and property value are represented by the same comparable Java type.
        int comparison = ((Comparable<Object>)actual).compareTo(expected);
        switch(op) {
        case "lt": return comparison < 0;
        case "le": return comparison <= 0;
        case "gt": return comparison > 0;
        case "ge": return comparison >= 0;
        default: return false;
        }
    }

    private Object normalizeOseValue(Object value) {
        if(value instanceof Date) {
            return ((Date)value).toInstant();
        }
        if(value instanceof OdmaObject) {
            return ((OdmaObject)value).getId().toString();
        }
        if(value instanceof OdmaId) {
            return value.toString();
        }
        if(value instanceof Float) {
            float number = (Float)value;
            return Float.isNaN(number) ? null : number + 0.0f;
        }
        if(value instanceof Double) {
            double number = (Double)value;
            return Double.isNaN(number) ? null : number + 0.0d;
        }
        return value;
    }

    private Object convertOseLiteral(OdmaType type, OseValue literal) {
        switch(type) {
        case STRING:
        case ID:
        case REFERENCE:
            return literal instanceof OseString ? ((OseString)literal).getValue() : null;
        case BOOLEAN:
            return literal instanceof OseBoolean ? ((OseBoolean)literal).getValue() : null;
        case DATETIME:
            return literal instanceof OseString
                    ? OffsetDateTime.parse(((OseString)literal).getValue()).toInstant() : null;
        default:
            if(!(literal instanceof OseNumber)) {
                return null;
            }
        }
        OseNumber number = (OseNumber)literal;
        switch(type) {
        case SHORT: return number.bigDecimalValue().shortValueExact();
        case INTEGER: return number.intValue();
        case LONG: return number.longValue();
        case FLOAT:
            float floatValue = number.floatValue();
            return Float.isFinite(floatValue) ? floatValue + 0.0f : null;
        case DOUBLE:
            double doubleValue = number.doubleValue();
            return Double.isFinite(doubleValue) ? doubleValue + 0.0d : null;
        default: return null;
        }
    }

    private List<OdmaObject> searchFtse(String query) throws OdmaQuerySyntaxException {
        FtseExpression ftse;
        try {
            ftse = FtseParser.parse(query);
        } catch (FtseParseException fpe) {
            throw new OdmaQuerySyntaxException(fpe);
        }
        LinkedList<OdmaObject> result = new LinkedList<OdmaObject>();
        for(OdmaObject obj : objects.values()) {
            if(testIsLatest(obj) && testFtse(obj, ftse)) {
                result.add(obj);
            }
        }
        return result;
    }

    private boolean testFtse(OdmaObject obj, FtseExpression ftse) {
        if(!(obj instanceof OdmaDocument)) {
            return false;
        }
        OdmaDocument doc = (OdmaDocument)obj;
        for(OdmaContentElement ce : doc.getContentElements()) {
            if(ce instanceof OdmaDataContentElement) {
                OdmaContent content = ((OdmaDataContentElement)ce).getContent();
                if(content != null && testFtse(content, ftse)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean testFtse(OdmaContent content, FtseExpression ftse) {
        byte[] bytes;
        try {
            bytes = readFtseContent(content);
        } catch(IOException | OdmaRuntimeException | IllegalArgumentException e) {
            // Unreadable content cannot satisfy the expression, even when it contains an exclusion.
            return false;
        }
        foldAsciiCase(bytes);
        return testFtse(bytes, ftse);
    }

    private byte[] readFtseContent(OdmaContent content) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try(BufferedInputStream input = new BufferedInputStream(content.getStream())) {
            if(isZip(input)) {
                try(ZipInputStream zip = new ZipInputStream(input)) {
                    boolean firstFile = true;
                    ZipEntry entry;
                    while((entry = zip.getNextEntry()) != null) {
                        if(entry.isDirectory()) {
                            continue;
                        }
                        if(!firstFile) {
                            // Keep adjacent entries from forming an artificial word or phrase.
                            bytes.write(0);
                        }
                        appendFtseBytes(zip, bytes, buffer);
                        firstFile = false;
                    }
                }
            } else {
                appendFtseBytes(input, bytes, buffer);
            }
        }
        return bytes.toByteArray();
    }

    private boolean isZip(BufferedInputStream input) throws IOException {
        input.mark(4);
        int first = input.read();
        int second = input.read();
        int third = input.read();
        int fourth = input.read();
        input.reset();
        // A ZIP starts with a local file header, or an end record if the archive is empty.
        return first == 'P' && second == 'K'
                && ((third == 3 && fourth == 4) || (third == 5 && fourth == 6));
    }

    private void appendFtseBytes(InputStream input, ByteArrayOutputStream output, byte[] buffer) throws IOException {
        int count;
        while((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
    }

    private boolean testFtse(byte[] content, FtseExpression ftse) {
        if(ftse instanceof FtseAnd) {
            for(FtseExpression operand : ((FtseAnd)ftse).getOperands()) {
                if(!testFtse(content, operand)) {
                    return false;
                }
            }
            return true;
        }
        if(ftse instanceof FtseOr) {
            for(FtseExpression operand : ((FtseOr)ftse).getOperands()) {
                if(testFtse(content, operand)) {
                    return true;
                }
            }
            return false;
        }
        if(ftse instanceof FtseNot) {
            return !testFtse(content, ((FtseNot)ftse).getOperand());
        }
        if(ftse instanceof FtseTerm) {
            return containsFtseText(content, ((FtseTerm)ftse).getValue());
        }
        if(ftse instanceof FtsePhrase) {
            return containsFtseText(content, ((FtsePhrase)ftse).getValue());
        }
        return false;
    }

    private boolean containsFtseText(byte[] content, String text) {
        byte[] needle = text.getBytes(StandardCharsets.UTF_8);
        foldAsciiCase(needle);
        for(int start = 0; start <= content.length - needle.length; start++) {
            int offset = 0;
            while(offset < needle.length && content[start + offset] == needle[offset]) {
                offset++;
            }
            if(offset == needle.length) {
                return true;
            }
        }
        return false;
    }

    private void foldAsciiCase(byte[] bytes) {
        for(int i = 0; i < bytes.length; i++) {
            if(bytes[i] >= 'A' && bytes[i] <= 'Z') {
                bytes[i] = (byte)(bytes[i] + ('a' - 'A'));
            }
        }
    }

}

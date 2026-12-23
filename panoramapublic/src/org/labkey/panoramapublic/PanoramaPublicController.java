/*
 * Copyright (c) 2014-2026 LabKey Corporation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.labkey.panoramapublic;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import org.apache.commons.validator.routines.EmailValidator;
import org.apache.commons.validator.routines.UrlValidator;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.json.JSONObject;
import org.labkey.api.action.ApiResponse;
import org.labkey.api.action.ApiSimpleResponse;
import org.labkey.api.action.ConfirmAction;
import org.labkey.api.action.FormHandlerAction;
import org.labkey.api.action.FormViewAction;
import org.labkey.api.action.LabKeyError;
import org.labkey.api.action.MutatingApiAction;
import org.labkey.api.action.ReadOnlyApiAction;
import org.labkey.api.action.ReturnUrlForm;
import org.labkey.api.action.SimpleErrorView;
import org.labkey.api.action.SimpleStreamAction;
import org.labkey.api.action.SimpleViewAction;
import org.labkey.api.action.SpringActionController;
import org.labkey.api.admin.AdminUrls;
import org.labkey.api.announcements.api.Announcement;
import org.labkey.api.announcements.api.AnnouncementService;
import org.labkey.api.attachments.Attachment;
import org.labkey.api.attachments.AttachmentFile;
import org.labkey.api.attachments.AttachmentForm;
import org.labkey.api.attachments.AttachmentParent;
import org.labkey.api.attachments.BaseDownloadAction;
import org.labkey.api.attachments.ByteArrayAttachmentFile;
import org.labkey.api.data.ActionButton;
import org.labkey.api.data.BeanViewForm;
import org.labkey.api.data.ButtonBar;
import org.labkey.api.data.ColumnInfo;
import org.labkey.api.data.Container;
import org.labkey.api.data.ContainerFilter;
import org.labkey.api.data.ContainerManager;
import org.labkey.api.data.ContainerService;
import org.labkey.api.data.CoreSchema;
import org.labkey.api.data.DataRegion;
import org.labkey.api.data.DataRegionSelection;
import org.labkey.api.data.DbScope;
import org.labkey.api.data.NormalContainerType;
import org.labkey.api.data.PropertyManager;
import org.labkey.api.data.PropertyManager.WritablePropertyMap;
import org.labkey.api.data.SQLFragment;
import org.labkey.api.data.SimpleFilter;
import org.labkey.api.data.Sort;
import org.labkey.api.data.TableInfo;
import org.labkey.api.exp.api.ExpExperiment;
import org.labkey.api.exp.api.ExpRun;
import org.labkey.api.exp.api.ExperimentService;
import org.labkey.api.files.FileContentService;
import org.labkey.api.files.view.FilesWebPart;
import org.labkey.api.jsp.FormPage;
import org.labkey.api.module.DefaultFolderType;
import org.labkey.api.module.FolderType;
import org.labkey.api.module.FolderTypeManager;
import org.labkey.api.module.Module;
import org.labkey.api.module.ModuleLoader;
import org.labkey.api.module.ModuleProperty;
import org.labkey.api.pipeline.LocalDirectory;
import org.labkey.api.pipeline.PipeRoot;
import org.labkey.api.pipeline.PipelineJob;
import org.labkey.api.pipeline.PipelineService;
import org.labkey.api.pipeline.PipelineStatusFile;
import org.labkey.api.pipeline.PipelineStatusUrls;
import org.labkey.api.pipeline.PipelineUrls;
import org.labkey.api.pipeline.PipelineValidationException;
import org.labkey.api.portal.ProjectUrls;
import org.labkey.api.query.DetailsURL;
import org.labkey.api.query.FieldKey;
import org.labkey.api.query.FilteredTable;
import org.labkey.api.query.QuerySettings;
import org.labkey.api.query.QueryView;
import org.labkey.api.query.ValidationException;
import org.labkey.api.security.AdminConsoleAction;
import org.labkey.api.security.Encryption;
import org.labkey.api.security.Group;
import org.labkey.api.security.LoginManager;
import org.labkey.api.security.MutableSecurityPolicy;
import org.labkey.api.security.PrincipalType;
import org.labkey.api.security.RequiresAnyOf;
import org.labkey.api.security.RequiresLogin;
import org.labkey.api.security.RequiresPermission;
import org.labkey.api.security.RequiresSiteAdmin;
import org.labkey.api.security.SecurityManager;
import org.labkey.api.security.SecurityPolicyManager;
import org.labkey.api.security.User;
import org.labkey.api.security.UserManager;
import org.labkey.api.security.UserUrls;
import org.labkey.api.security.ValidEmail;
import org.labkey.api.security.permissions.AbstractActionPermissionTest;
import org.labkey.api.security.permissions.AdminOperationsPermission;
import org.labkey.api.security.permissions.AdminPermission;
import org.labkey.api.security.permissions.DeletePermission;
import org.labkey.api.security.permissions.InsertPermission;
import org.labkey.api.security.permissions.ReadPermission;
import org.labkey.api.security.permissions.UpdatePermission;
import org.labkey.api.security.roles.ProjectAdminRole;
import org.labkey.api.security.roles.ReaderRole;
import org.labkey.api.settings.AppProps;
import org.labkey.api.targetedms.IModification;
import org.labkey.api.targetedms.ITargetedMSRun;
import org.labkey.api.targetedms.TargetedMSService;
import org.labkey.api.targetedms.TargetedMSUrls;
import org.labkey.api.util.ButtonBuilder;
import org.labkey.api.util.DOM;
import org.labkey.api.util.DateUtil;
import org.labkey.api.util.ExceptionUtil;
import org.labkey.api.util.FileUtil;
import org.labkey.api.util.HtmlString;
import org.labkey.api.util.LinkBuilder;
import org.labkey.api.util.MimeMap.MimeType;
import org.labkey.api.util.PageFlowUtil;
import org.labkey.api.util.Pair;
import org.labkey.api.util.TestContext;
import org.labkey.api.util.URLHelper;
import org.labkey.api.util.logging.LogHelper;
import org.labkey.api.view.ActionURL;
import org.labkey.api.view.AjaxCompletion;
import org.labkey.api.view.DataView;
import org.labkey.api.view.DetailsView;
import org.labkey.api.view.HtmlView;
import org.labkey.api.view.HttpView;
import org.labkey.api.view.InsertView;
import org.labkey.api.view.JspView;
import org.labkey.api.view.NavTree;
import org.labkey.api.view.NotFoundException;
import org.labkey.api.view.Portal;
import org.labkey.api.view.RedirectException;
import org.labkey.api.view.ShortURLRecord;
import org.labkey.api.view.ShortURLService;
import org.labkey.api.view.UnauthorizedException;
import org.labkey.api.view.UpdateView;
import org.labkey.api.view.VBox;
import org.labkey.api.view.ViewBackgroundInfo;
import org.labkey.api.view.ViewContext;
import org.labkey.api.view.ViewForm;
import org.labkey.api.view.ViewServlet;
import org.labkey.api.view.WebPartFactory;
import org.labkey.api.view.WebPartView;
import org.labkey.api.view.template.ClientDependency;
import org.labkey.api.view.template.PageConfig;
import org.labkey.api.wiki.WikiRendererType;
import org.labkey.api.wiki.WikiRenderingService;
import org.labkey.api.writer.PrintWriters;
import org.labkey.panoramapublic.bluesky.BlueskyApiClient;
import org.labkey.panoramapublic.bluesky.BlueskyException;
import org.labkey.panoramapublic.bluesky.BlueskyLinksManager;
import org.labkey.panoramapublic.bluesky.BlueskySettings;
import org.labkey.panoramapublic.bluesky.BlueskySettingsManager;
import org.labkey.panoramapublic.bluesky.PanoramaPublicLogoAttachmentParent;
import org.labkey.panoramapublic.bluesky.PanoramaPublicLogoManager;
import org.labkey.panoramapublic.catalog.CatalogEntrySettings;
import org.labkey.panoramapublic.catalog.CatalogImageAttachmentParent;
import org.labkey.panoramapublic.chromlib.ChromLibStateManager;
import org.labkey.panoramapublic.datacite.DataCiteException;
import org.labkey.panoramapublic.datacite.DataCiteService;
import org.labkey.panoramapublic.datacite.Doi;
import org.labkey.panoramapublic.datacite.DoiMetadata;
import org.labkey.panoramapublic.message.PrivateDataMessageScheduler;
import org.labkey.panoramapublic.message.PrivateDataReminderSettings;
import org.labkey.panoramapublic.model.CatalogEntry;
import org.labkey.panoramapublic.model.DataLicense;
import org.labkey.panoramapublic.model.DatasetStatus;
import org.labkey.panoramapublic.model.ExperimentAnnotations;
import org.labkey.panoramapublic.model.Journal;
import org.labkey.panoramapublic.model.JournalExperiment;
import org.labkey.panoramapublic.model.JournalSubmission;
import org.labkey.panoramapublic.model.PxXml;
import org.labkey.panoramapublic.model.Submission;
import org.labkey.panoramapublic.model.speclib.SpecLibDependencyType;
import org.labkey.panoramapublic.model.speclib.SpecLibInfo;
import org.labkey.panoramapublic.model.speclib.SpecLibSourceType;
import org.labkey.panoramapublic.model.speclib.SpectralLibrary;
import org.labkey.panoramapublic.model.validation.DataValidation;
import org.labkey.panoramapublic.model.validation.PxStatus;
import org.labkey.panoramapublic.model.validation.Status;
import org.labkey.panoramapublic.ncbi.MockNcbiPublicationSearchService;
import org.labkey.panoramapublic.ncbi.NcbiApiKeyCheck;
import org.labkey.panoramapublic.ncbi.NcbiConstants.DB;
import org.labkey.panoramapublic.ncbi.NcbiPublicationSearchService;
import org.labkey.panoramapublic.ncbi.NcbiPublicationSearchServiceImpl;
import org.labkey.panoramapublic.ncbi.PublicationMatch;
import org.labkey.panoramapublic.pipeline.CopyExperimentPipelineJob;
import org.labkey.panoramapublic.pipeline.PostPanoramaPublicMessageJob;
import org.labkey.panoramapublic.pipeline.PrivateDataReminderJob;
import org.labkey.panoramapublic.pipeline.PxDataValidationPipelineJob;
import org.labkey.panoramapublic.pipeline.PxValidationPipelineProvider;
import org.labkey.panoramapublic.proteomexchange.ChemElement;
import org.labkey.panoramapublic.proteomexchange.ExperimentModificationGetter;
import org.labkey.panoramapublic.proteomexchange.Formula;
import org.labkey.panoramapublic.proteomexchange.NcbiUtils;
import org.labkey.panoramapublic.proteomexchange.ProteomeXchangeService;
import org.labkey.panoramapublic.proteomexchange.ProteomeXchangeServiceException;
import org.labkey.panoramapublic.proteomexchange.PsiInstrumentParser;
import org.labkey.panoramapublic.proteomexchange.PxException;
import org.labkey.panoramapublic.proteomexchange.PxHtmlWriter;
import org.labkey.panoramapublic.proteomexchange.PxXmlWriter;
import org.labkey.panoramapublic.proteomexchange.UnimodModification;
import org.labkey.panoramapublic.proteomexchange.UnimodModifications;
import org.labkey.panoramapublic.proteomexchange.UnimodUtil;
import org.labkey.panoramapublic.query.CatalogEntryManager;
import org.labkey.panoramapublic.query.CatalogEntryManager.CatalogEntryType;
import org.labkey.panoramapublic.query.DataValidationManager;
import org.labkey.panoramapublic.query.DataValidationManager.MissingMetadata;
import org.labkey.panoramapublic.query.DatasetStatusManager;
import org.labkey.panoramapublic.query.ExperimentAnnotationsManager;
import org.labkey.panoramapublic.query.JournalManager;
import org.labkey.panoramapublic.query.ModificationInfoManager;
import org.labkey.panoramapublic.query.MyDataTableInfo;
import org.labkey.panoramapublic.query.PxXmlManager;
import org.labkey.panoramapublic.query.SpecLibInfoManager;
import org.labkey.panoramapublic.query.SubmissionManager;
import org.labkey.panoramapublic.query.modification.ExperimentIsotopeModInfo;
import org.labkey.panoramapublic.query.modification.ExperimentModInfo;
import org.labkey.panoramapublic.query.modification.ExperimentStructuralModInfo;
import org.labkey.panoramapublic.query.modification.ModificationsView;
import org.labkey.panoramapublic.query.speclib.SpecLibView;
import org.labkey.panoramapublic.security.PanoramaPublicSubmitterPermission;
import org.labkey.panoramapublic.speclib.LibSourceFile;
import org.labkey.panoramapublic.speclib.SpecLibReader;
import org.labkey.panoramapublic.speclib.SpecLibReaderException;
import org.labkey.panoramapublic.view.PanoramaPublicRunListView;
import org.labkey.panoramapublic.view.expannotations.ExperimentAnnotationsFormDataRegion;
import org.labkey.panoramapublic.view.expannotations.TargetedMSExperimentWebPart;
import org.labkey.panoramapublic.view.expannotations.TargetedMSExperimentsWebPart;
import org.labkey.panoramapublic.view.publish.CatalogEntryWebPart;
import org.labkey.vfs.FileLike;
import org.labkey.vfs.FileSystemLike;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.web.servlet.ModelAndView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.labkey.api.targetedms.TargetedMSService.FolderType.Experiment;
import static org.labkey.api.targetedms.TargetedMSService.FolderType.Library;
import static org.labkey.api.targetedms.TargetedMSService.FolderType.LibraryProtein;
import static org.labkey.api.targetedms.TargetedMSService.RAW_FILES_DIR;
import static org.labkey.api.targetedms.TargetedMSService.RAW_FILES_TAB;
import static org.labkey.api.util.DOM.A;
import static org.labkey.api.util.DOM.Attribute.action;
import static org.labkey.api.util.DOM.Attribute.border;
import static org.labkey.api.util.DOM.Attribute.checked;
import static org.labkey.api.util.DOM.Attribute.colspan;
import static org.labkey.api.util.DOM.Attribute.height;
import static org.labkey.api.util.DOM.Attribute.href;
import static org.labkey.api.util.DOM.Attribute.method;
import static org.labkey.api.util.DOM.Attribute.name;
import static org.labkey.api.util.DOM.Attribute.src;
import static org.labkey.api.util.DOM.Attribute.style;
import static org.labkey.api.util.DOM.Attribute.type;
import static org.labkey.api.util.DOM.Attribute.valign;
import static org.labkey.api.util.DOM.Attribute.value;
import static org.labkey.api.util.DOM.Attribute.width;
import static org.labkey.api.util.DOM.B;
import static org.labkey.api.util.DOM.BR;
import static org.labkey.api.util.DOM.DIV;
import static org.labkey.api.util.DOM.EM;
import static org.labkey.api.util.DOM.H3;
import static org.labkey.api.util.DOM.IMG;
import static org.labkey.api.util.DOM.INPUT;
import static org.labkey.api.util.DOM.LI;
import static org.labkey.api.util.DOM.LK;
import static org.labkey.api.util.DOM.LK.ERRORS;
import static org.labkey.api.util.DOM.LK.FORM;
import static org.labkey.api.util.DOM.LK.errorClass;
import static org.labkey.api.util.DOM.OL;
import static org.labkey.api.util.DOM.Renderable;
import static org.labkey.api.util.DOM.SPAN;
import static org.labkey.api.util.DOM.STRONG;
import static org.labkey.api.util.DOM.TABLE;
import static org.labkey.api.util.DOM.TBODY;
import static org.labkey.api.util.DOM.TD;
import static org.labkey.api.util.DOM.TH;
import static org.labkey.api.util.DOM.THEAD;
import static org.labkey.api.util.DOM.TR;
import static org.labkey.api.util.DOM.UL;
import static org.labkey.api.util.DOM.at;
import static org.labkey.api.util.DOM.cl;
import static org.labkey.panoramapublic.ncbi.NcbiConstants.PUBMED_ID;

public class PanoramaPublicController extends SpringActionController
{
    private static final DefaultActionResolver _actionResolver = new DefaultActionResolver(PanoramaPublicController.class);
    public static final String NAME = "panoramapublic";
    public static final String PANORAMA_REVIEWER_PREFIX = "panorama+reviewer";


    public PanoramaPublicController()
    {
        setActionResolver(_actionResolver);
    }

    private static final Logger LOG = LogHelper.getLogger(PanoramaPublicController.class, "PanoramaPublicController requests");

    // ------------------------------------------------------------------------
    // BEGIN Actions for journal groups.
    // ------------------------------------------------------------------------
    @AdminConsoleAction
    @RequiresPermission(AdminOperationsPermission.class)
    public static class PanoramaPublicAdminViewAction extends SimpleViewAction
    {
        @Override
        public ModelAndView getView(Object o, BindException errors)
        {
            QuerySettings qSettings = new QuerySettings(getViewContext(), "Journals", "Journal");
            QueryView qView = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), qSettings, null);
            qView.setShowDetailsColumn(true);
            DetailsURL detailsUrl = new DetailsURL(new ActionURL(JournalGroupDetailsAction.class, getContainer()), Collections.singletonMap("id", "id"));
            qView.setDetailsURL(detailsUrl);
            qView.setFrame(WebPartView.FrameType.NONE);

            VBox view = new VBox();
            view.addView(new HtmlView(DIV(at(style, "margin:5px;"),
                    "Journal groups are used in conjunction with the \"publication protocol\" implemented for the panoramapublic module. " +
                    "The goal of the publication protocol is to provide a mechanism to copy data associated with a manuscript from the author's project " +
                    "to a journal project. The main journal project on PanoramaWeb is Panorama Public. Other journal projects can be " +
                    "created for the purpose of testing. " +
                    "Creating a new \"Journal\" group via this admin console does the following:",
                    OL(
                            LI("Creates a new project with the appropriate web parts added"),
                            LI("Creates a new security group for project administrators"),
                            LI("Creates an entry in the Journal table of the panoramapublic schema")
                    ),
                    DIV(LinkBuilder.labkeyLink("Create a new journal group", new ActionURL(CreateJournalGroupAction.class, getContainer())))
            )));

            view.addView(qView);
            view.addView(getPXCredentialsLink());
            view.addView(getDataCiteCredentialsLink());
            view.addView(getBlueskySettingsLink());
            view.addView(getPanoramaPublicCatalogSettingsLink());
            view.addView(getPrivateDataReminderSettingsLink());
            view.addView(getPostSupportMessageLink());
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Panorama Public Settings");
            return view;
        }

        private ModelAndView getPXCredentialsLink()
        {
            ActionURL url = new ActionURL(ManageProteomeXchangeCredentials.class, getContainer());
            return new HtmlView(DIV(
                at(style, "margin-top:20px;"),
                LinkBuilder.labkeyLink("Set ProteomeXchange Credentials", url)
            ));
        }

        private ModelAndView getDataCiteCredentialsLink()
        {
            ActionURL url = new ActionURL(ManageDataCiteCredentials.class, getContainer());
            return new HtmlView(DIV(
                at(style, "margin-top:20px;"),
                LinkBuilder.labkeyLink("Set DataCite Credentials", url)
            ));
        }

        private ModelAndView getBlueskySettingsLink()
        {
            ActionURL url = new ActionURL(ManageBlueskySettings.class, getContainer());
            return new HtmlView(DIV(
                at(style, "margin-top:20px;"),
                LinkBuilder.labkeyLink("Bluesky Settings", url)
            ));
        }

        private ModelAndView getPanoramaPublicCatalogSettingsLink()
        {
            ActionURL url = new ActionURL(ManageCatalogEntrySettings.class, getContainer());
            return new HtmlView(DIV(
                at(style, "margin-top:20px;"),
                LinkBuilder.labkeyLink("Panorama Public Catalog Settings", url)
            ));
        }

        private ModelAndView getPostSupportMessageLink()
        {
            Journal panoramaPublic = JournalManager.getJournal(JournalManager.PANORAMA_PUBLIC);
            if (panoramaPublic != null)
            {
                ActionURL url = new ActionURL(CreatePanoramaPublicMessageAction.class, panoramaPublic.getProject());
                return new HtmlView(DIV(
                    at(style, "margin-top:20px;"),
                    LinkBuilder.labkeyLink("Post to Panorama Public Support Messages", url)
                ));
            }
            return null;
        }

        private ModelAndView getPrivateDataReminderSettingsLink()
        {
            ActionURL url = new ActionURL(PrivateDataReminderSettingsAction.class, getContainer());
            return new HtmlView(DIV(
                    at(style, "margin-top:20px;"),
                    LinkBuilder.labkeyLink("Private Data Reminder Settings", url)
            ));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class CreateJournalGroupAction extends FormViewAction<CreateJournalGroupForm>
    {
        private Journal _journal;

        @Override
        public void validateCommand(CreateJournalGroupForm target, Errors errors) {}


        @Override
        public ModelAndView getView(CreateJournalGroupForm form, boolean reshow, BindException errors)
        {
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/createJournalGroup.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Create New Journal Group");
            return view;
        }

        @Override
        public boolean handlePost(CreateJournalGroupForm form, BindException errors)
        {
            // Validate the group name.
            String message = UserManager.validGroupName(form.getGroupName(), PrincipalType.GROUP);
            if(message != null)
            {
                errors.addError(new LabKeyError(message));
            }
            else
            {
                Integer groupId = org.labkey.api.security.SecurityManager.getGroupId(null, form.getGroupName(), null, false);
                if (groupId != null)
                {
                    errors.addError(new LabKeyError("Group with name " + form.getGroupName() + " already exists."));
                }
            }

            // Validate the project name.
            StringBuilder error = new StringBuilder();
            if (Container.isLegalName(form.getProjectName(), true, error))
            {
                if (ContainerManager.getRoot().getChild(form.getProjectName()) != null)
                {
                    errors.addError(new LabKeyError("Project name " + form.getProjectName() + " already exists."));
                }
            }
            else if(!error.isEmpty())
            {
                errors.addError(new LabKeyError(error.toString()));
            }

            // Validate the journal name
            if(StringUtils.isBlank(form.getJournalName()))
            {
                errors.addError(new LabKeyError("Journal name cannot be blank."));
            }
            else
            {
                if(JournalManager.getJournal(form.getJournalName()) != null)
                {
                    errors.addError(new LabKeyError("Journal with name " + form.getJournalName() + " already exists"));
                }
            }

            if(errors.getErrorCount() > 0)
            {
                return false;
            }

            try (DbScope.Transaction transaction = CoreSchema.getInstance().getSchema().getScope().ensureTransaction())
            {
                // Create the project.
                Container container = ContainerManager.createContainer(ContainerManager.getRoot(), form.getProjectName(), null, null, NormalContainerType.NAME, getUser());

                // Enable the PanoramaPublic module in this project folder
                Set<Module> activeModules = new HashSet<>(container.getActiveModules());
                activeModules.add(ModuleLoader.getInstance().getModule(PanoramaPublicModule.class));
                container.setActiveModules(activeModules);

                // Set the folder type to "Targeted MS".
                FolderType type = FolderTypeManager.get().getFolderType(TargetedMSService.FOLDER_TYPE_NAME);
                container.setFolderType(type, getUser());
                // Make this an "Experiment data" folder.
                Module targetedMSModule = ModuleLoader.getInstance().getModule(TargetedMSService.MODULE_NAME);
                ModuleProperty moduleProperty = targetedMSModule.getModuleProperties().get(TargetedMSService.FOLDER_TYPE_PROP_NAME);
                moduleProperty.saveValue(getUser(), container, Experiment.toString());
                // Display only the "Targeted MS Experiment List" webpart.
                Portal.WebPart webPart = Portal.getPortalPart(TargetedMSExperimentsWebPart.WEB_PART_NAME).createWebPart();
                List<Portal.WebPart> newWebParts = Collections.singletonList(webPart);
                Portal.saveParts(container, DefaultFolderType.DEFAULT_DASHBOARD, newWebParts);
                Portal.saveParts(container, Portal.DEFAULT_PORTAL_PAGE_ID, newWebParts); // this will remove the TARGETED_MS_SETUP

                // Add the permissions group
                Group group = SecurityManager.createGroup(container, form.getGroupName(), getUser());

                // Assign project admin role to the group.
                MutableSecurityPolicy policy = new MutableSecurityPolicy(SecurityPolicyManager.getPolicy(container));
                policy.addRoleAssignment(group, ProjectAdminRole.class);
                SecurityPolicyManager.savePolicy(policy, getUser());

                // Add the journal
                _journal = new Journal();
                _journal.setName(form.getJournalName());
                _journal.setLabkeyGroupId(group.getUserId());
                _journal.setProject(container);
                JournalManager.saveJournal(_journal, getUser());

                transaction.commit();
            }

            return true;
        }

        @Override
        public URLHelper getSuccessURL(CreateJournalGroupForm newJournalGroupForm)
        {   if(_journal != null)
            {
                ActionURL url = new ActionURL(JournalGroupDetailsAction.class, getContainer());
                url.addParameter("id", _journal.getId());
                return url;
            }
            return null;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Create New Journal Group");
        }
    }

    private static void addPanoramaPublicAdminConsoleNav(NavTree root, Container container)
    {
        PageFlowUtil.urlProvider(AdminUrls.class).addAdminNavTrail(root, "Panorama Public Admin Console", PanoramaPublicAdminViewAction.class, container);
    }

    public static class CreateJournalGroupForm
    {
        private String _journalName;
        private String _groupName;
        private String _projectName;

        public String getJournalName()
        {
            return _journalName;
        }

        public void setJournalName(String journalName)
        {
            _journalName = journalName;
        }

        public String getGroupName()
        {
            return _groupName;
        }

        public void setGroupName(String groupName)
        {
            _groupName = groupName;
        }

        public String getProjectName()
        {
            return _projectName;
        }

        public void setProjectName(String projectName)
        {
            _projectName = projectName;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class DeleteJournalGroupAction extends ConfirmAction<JournalForm>
    {
        @Override
        public ModelAndView getConfirmView(JournalForm form, BindException errors)
        {
            return FormPage.getView("/org/labkey/panoramapublic/view/publish/deleteJournal.jsp", form);
        }

        @Override
        public boolean handlePost(JournalForm form, BindException errors)
        {
            Journal journal = form.lookupJournal();

            if(journal == null)
            {
                errors.addError(new LabKeyError("No journal found for journal ID  " + form.getId()));
                return false;
            }

            if(!JournalManager.getExperimentsForJournal(journal.getId()).isEmpty())
            {
                // Do not delete the journal via the Admin console link if it contains any published data.
                // The journal project can still be deleted from the LabKey UI, however.
                errors.addError(new LabKeyError("The journal project contains published experiments. It cannot be deleted."));
                return false;
            }

            try(DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
            {
                // Delete the journal.
                JournalManager.delete(journal, getUser());

                // Delete the permissions group created for this journal.
                SecurityManager.deleteGroup(SecurityManager.getGroup(journal.getLabkeyGroupId()), getUser());

                // Delete the project created for this journal.
                ContainerManager.delete(journal.getProject(), getUser());

                transaction.commit();
            }

            return true;
        }

        @Override
        public void validateCommand(JournalForm form, Errors errors)
        {
        }

        @Override
        public @NotNull URLHelper getSuccessURL(JournalForm form)
        {
            return new ActionURL(PanoramaPublicAdminViewAction.class, getContainer());
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class JournalGroupDetailsAction extends SimpleViewAction<JournalForm>
    {
        @Override
        public ModelAndView getView(JournalForm form, BindException errors)
        {
            Journal journal = form.lookupJournal();
            if(journal == null)
            {
                errors.addError(new LabKeyError("No journal found for journal ID  " + form.getId()));
                return new SimpleErrorView(errors, true);
            }

            DataRegion journalDetails = new DataRegion();
            journalDetails.setColumns(PanoramaPublicManager.getTableInfoJournal().getColumns("Name", "LabkeyGroupId", "Project", "Created", "CreatedBy", "SupportContainer"));

            ButtonBar buttonBar = new ButtonBar();
            buttonBar.setStyle(ButtonBar.Style.separateButtons);
            if (getContainer().hasPermission(getUser(), AdminOperationsPermission.class))
            {
                ActionURL url = new ActionURL(DeleteJournalGroupAction.class, getViewContext().getContainer());
                ActionButton deleteJournalButton = new ActionButton(url, "Delete");
                deleteJournalButton.setActionType(ActionButton.Action.GET);
                buttonBar.add(deleteJournalButton);

                ActionURL changeSupportContainerUrl = new ActionURL(ChangeJournalSupportContainerAction.class, getContainer());
                ActionButton changeSupportContainerButton = new ActionButton(changeSupportContainerUrl, "Change Support Container");
                changeSupportContainerButton.setActionType(ActionButton.Action.GET);
                changeSupportContainerButton.setPrimary(false);
                buttonBar.add(changeSupportContainerButton);

                ActionURL addPublicDataUserUrl = new ActionURL(AddPublicDataUserAction.class, getContainer());
                ActionButton addPublicDataUserButton = new ActionButton(addPublicDataUserUrl, "Add Public Data User");
                addPublicDataUserButton.setActionType(ActionButton.Action.GET);
                addPublicDataUserButton.setPrimary(false);
                buttonBar.add(addPublicDataUserButton);
            }
            journalDetails.setButtonBar(buttonBar);

            DetailsView detailsView = new DetailsView(journalDetails, form.getId());

            QuerySettings qSettings = new QuerySettings(getViewContext(), "Experiments", "JournalExperiment");
            List<FieldKey> columns = new ArrayList<>();
            columns.add(FieldKey.fromParts("ExperimentAnnotationsId"));
            columns.add(FieldKey.fromParts("ShortAccessUrl"));
            columns.add(FieldKey.fromParts("ShortCopyUrl"));
            columns.add(FieldKey.fromParts("Copied"));
            qSettings.setFieldKeys(columns);
            qSettings.setBaseFilter(new SimpleFilter(FieldKey.fromParts("JournalId"), journal.getId()));
            qSettings.setContainerFilterName(ContainerFilter.Type.CurrentAndSubfolders.name());
            QueryView journalExperimentListView = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), qSettings, errors);
            // journalExperimentListView.setButtonBarPosition(DataRegion.ButtonBarPosition.NONE);

            VBox view = new VBox();
            view.addView(detailsView);
            view.addView(new HtmlView(DIV("This journal has access to the following Targeted MS experiments:")));
            view.addView(journalExperimentListView);
            view.setTitle("Journal group details");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Journal group details");
        }
    }

    public static class JournalForm extends IdForm
    {
        public Journal lookupJournal()
        {
            return JournalManager.getJournal(getId());
        }
    }

    public static class IdForm extends ViewForm
    {
        private int _id;

        public int getId()
        {
            return _id;
        }

        public void setId(int id)
        {
            _id = id;
        }
    }

    /*
    Support container for a Journal (e.g. "PanoramaPublic on panoramweb.org) is where new submission requests, as well as updates related to a submission
    are posted in a message board. By default, it is the same container as the Journal's project container. But site admins should be able to
    change it to another container.
     */
    @RequiresPermission(AdminOperationsPermission.class)
    public static class ChangeJournalSupportContainerAction extends FormViewAction<JournalSupportContainerForm>
    {
        private Journal _journal;
        @Override
        public void validateCommand(JournalSupportContainerForm form, Errors errors)
        {
            _journal = form.lookupJournal();
            if(_journal == null)
            {
                errors.reject(ERROR_MSG, "No journal found for journal ID  " + form.getId());
            }
            if(StringUtils.isBlank(form.getSupportContainerPath()))
            {
                errors.reject(ERROR_MSG, "Support container path cannot be blank");
            }
            else if(form.getSupportContainer() == null)
            {
                errors.reject(ERROR_MSG, "Could not find a container for the given path: '" + form.getSupportContainerPath() + "'");
            }
        }

        @Override
        public ModelAndView getView(JournalSupportContainerForm form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
                _journal = form.lookupJournal();
                if(_journal == null)
                {
                    errors.reject(ERROR_MSG, "Did not find a journal for journalId: " + form.getId());
                    return new SimpleErrorView(errors);
                }
                form.setSupportContainerPath(_journal.getSupportContainer().getPath());
            }

            VBox view = new VBox();
            if (errors.getErrorCount() > 0)
            {
                view.addView(new HtmlView(ERRORS(errors)));
            }

            view.addView(new HtmlView(
                    DIV("Support container is where messages for new requests are posted.  The default location is the main project container of the Journal.",
                            FORM(at(method, "POST", action, getChangeSupportContainerUrl(_journal.getId(), getContainer())),
                                SPAN(cl("labkey-form-label"), "Support Container Path"),
                                INPUT(at(type, "Text", name, "supportContainerPath", value, form.getSupportContainerPath())),
                                BR(),
                                new ButtonBuilder("Save").submit(true).build(),
                                new ButtonBuilder("Cancel").submit(false).href(getJournalGroupDetailsUrl(_journal.getId(), getContainer())).build()
                            )
                    )
            ));
            view.setTitle("Change Journal Support Container");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public boolean handlePost(JournalSupportContainerForm form, BindException errors) throws Exception
        {
            _journal.setSupportContainer(form.getSupportContainer());
            JournalManager.updateJournal(_journal, getUser());
            return true;
        }

        @Override
        public URLHelper getSuccessURL(JournalSupportContainerForm form)
        {
            return getJournalGroupDetailsUrl(form.getId(), getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            if(_journal != null)
            {
                root.addChild("Journal group details", getJournalGroupDetailsUrl(_journal.getId(), getContainer()));
            }
            root.addChild("Journal group support container");
        }
    }

    private static ActionURL getJournalGroupDetailsUrl(int journalId, Container container)
    {
        ActionURL url = new ActionURL(JournalGroupDetailsAction.class, container);
        url.addParameter("id", journalId);
        return url;
    }

    private static ActionURL getChangeSupportContainerUrl(int journalId, Container container)
    {
        ActionURL url = new ActionURL(ChangeJournalSupportContainerAction.class, container);
        url.addParameter("id", journalId);
        return url;
    }

    public static class JournalSupportContainerForm extends JournalForm
    {
        private String _supportContainerPath;

        public String getSupportContainerPath()
        {
            return _supportContainerPath;
        }

        public void setSupportContainerPath(String supportContainerPath)
        {
            _supportContainerPath = supportContainerPath;
        }

        public Container getSupportContainer()
        {
            if(!StringUtils.isBlank(_supportContainerPath))
            {
                return ContainerService.get().getForPath(_supportContainerPath);
            }
            return null;
        }
    }

    /*
    Set the user account that can be used to download public datasets on Panorama Public with a WebDAV client such as
    Cyberduck, or by mapping a network drive in Windows. Anonymous downloads do not work with WebDAV.
     */
    @RequiresPermission(AdminOperationsPermission.class)
    public static class AddPublicDataUserAction extends FormViewAction<PublicDataUseForm>
    {
        private Journal _journal;
        @Override
        public void validateCommand(PublicDataUseForm form, Errors errors)
        {
            _journal = form.lookupJournal();
            if (_journal == null)
            {
                errors.reject(ERROR_MSG, "No journal found for journal Id " + form.getId());
            }
            if (StringUtils.isBlank(form.getUserEmail()))
            {
                errors.reject(ERROR_MSG, "User email cannot be blank");
            }
            if (StringUtils.isBlank(form.getUserPassword()))
            {
                errors.reject(ERROR_MSG, "User password cannot be blank");
            }
        }

        @Override
        public ModelAndView getView(PublicDataUseForm form, boolean reshow, BindException errors)
        {
            if (!reshow)
            {
                _journal = form.lookupJournal();
                if (_journal == null)
                {
                    errors.reject(ERROR_MSG, "No journal found for journal Id " + form.getId());
                    return new SimpleErrorView(errors);
                }
                JournalManager.PublicDataUser publicDataUser = JournalManager.getPublicDataUser(_journal);
                if (publicDataUser != null)
                {
                    form.setUserEmail(publicDataUser.getEmail());
                }
            }

            HtmlView view = new HtmlView(
                    DIV(
                            ERRORS(errors),
                            "Enter the email address for the user account that can be used to download public datasets in a WebDAV client",
                            FORM(at(method, "POST", action, new ActionURL(AddPublicDataUserAction.class, getContainer()).addParameter("id", _journal.getId())),
                                    SPAN(cl("labkey-form-label"), "User Email Address"),
                                    INPUT(at(type, "Text", name, "userEmail", value, form.getUserEmail())),
                                    BR(),
                                    SPAN(cl("labkey-form-label"), "User Password"),
                                    INPUT(at(type, "Text", name, "userPassword", value, "")),
                                    BR(),
                                    new ButtonBuilder("Save").submit(true).build(),
                                    new ButtonBuilder("Cancel").submit(false).href(getJournalGroupDetailsUrl(_journal.getId(), getContainer())).build()
                            )
                    )
            );
            view.setTitle("Add Public Data User");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public boolean handlePost(PublicDataUseForm form, BindException errors)
        {
            ValidEmail validEmail;
            try
            {
                validEmail = new ValidEmail(form.getUserEmail());
            }
            catch (ValidEmail.InvalidEmailException e)
            {
                errors.reject(ERROR_MSG, "Invalid email address");
                return false;
            }
            User user = UserManager.getUser(validEmail);
            if (user == null)
            {
                errors.reject(ERROR_MSG, "User with given email address does not exist");
                return false;
            }
            if (!LoginManager.matchPassword(form.getUserPassword(), LoginManager.getPasswordHash(user)))
            {
                errors.reject(ERROR_MSG, "Incorrect password for " + user.getEmail());
                return false;
            }
            JournalManager.savePublicDataUser(_journal, user, form.getUserPassword());
            return true;
        }

        @Override
        public URLHelper getSuccessURL(PublicDataUseForm form)
        {
            return getJournalGroupDetailsUrl(form.getId(), getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Configure Public Data User");
        }
    }

    public static class PublicDataUseForm extends JournalForm
    {
        private String _userEmail;
        private String _userPassword;

        public String getUserEmail()
        {
            return _userEmail;
        }

        public void setUserEmail(String userEmail)
        {
            _userEmail = userEmail;
        }

        public String getUserPassword()
        {
            return _userPassword;
        }

        public void setUserPassword(String userPassword)
        {
            _userPassword = userPassword;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ManageDataCiteCredentials extends FormViewAction<DataCiteCredentialsForm>
    {
        @Override
        public void validateCommand(DataCiteCredentialsForm form, Errors errors)
        {
            String user = form.getProdUser();
            String password = form.getPassword();
            String doiPrefix = form.getDoiPrefix();

            if (StringUtils.isBlank(user))
            {
                errors.reject(ERROR_MSG, "User name cannot be blank");
            }
            if (StringUtils.isBlank(password))
            {
                errors.reject(ERROR_MSG, "Password cannot be blank");
            }
            if (StringUtils.isBlank(doiPrefix))
            {
                errors.reject(ERROR_MSG, "DOI prefix cannot be blank");
            }

            String testUser = form.getTestUser();
            String testPassword = form.getTestPassword();
            String testDoiPrefix = form.getTestDoiPrefix();
            if (StringUtils.isBlank(testUser))
            {
                errors.reject(ERROR_MSG, "Test user name cannot be blank");
            }
            if (StringUtils.isBlank(testPassword))
            {
                errors.reject(ERROR_MSG, "Test password cannot be blank");
            }
            if (StringUtils.isBlank(testDoiPrefix))
            {
                errors.reject(ERROR_MSG, "Test DOI prefix cannot be blank");
            }
        }

        @Override
        public boolean handlePost(DataCiteCredentialsForm form, BindException errors)
        {
            WritablePropertyMap map = PropertyManager.getEncryptedStore().getWritableProperties(DataCiteService.CREDENTIALS, true);
            map.put(DataCiteService.USER, form.getProdUser());
            map.put(DataCiteService.PASSWORD, form.getPassword());
            map.put(DataCiteService.PREFIX, form.getDoiPrefix());
            map.put(DataCiteService.TEST_USER, form.getTestUser());
            map.put(DataCiteService.TEST_PASSWORD, form.getTestPassword());
            map.put(DataCiteService.TEST_PREFIX, form.getTestDoiPrefix());
            map.save();
            return true;
        }

        @Override
        public URLHelper getSuccessURL(DataCiteCredentialsForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(DataCiteCredentialsForm form)
        {
            ActionURL adminUrl = new ActionURL(PanoramaPublicAdminViewAction.class, getContainer());
            return new HtmlView(
                DIV(
                    "DataCite credentials saved!",
                    BR(),
                    LinkBuilder.labkeyLink("Back to Panorama Public Admin Console", adminUrl)
                )
            );
        }

        @Override
        public ModelAndView getView(DataCiteCredentialsForm form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
                WritablePropertyMap map = PropertyManager.getEncryptedStore().getWritableProperties(DataCiteService.CREDENTIALS, false);
                if(map != null)
                {
                    // Force the user to re-enter the passwords; do not set them in the form

                    form.setProdUser(map.get(DataCiteService.USER));
                    form.setDoiPrefix(map.get(DataCiteService.PREFIX));

                    form.setTestUser(map.get(DataCiteService.TEST_USER));
                    form.setTestDoiPrefix(map.get(DataCiteService.TEST_PREFIX));
                }
            }
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/manageDataCiteCredentials.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("DataCite Credentials");
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Set DataCite Credentials");
        }
    }

    public static class DataCiteCredentialsForm
    {
        private String _prodUser;
        private String _password;
        private String _doiPrefix;
        private String _testUser;
        private String _testPassword;
        private String _testDoiPrefix;

        public String getTestUser()
        {
            return _testUser;
        }

        public void setTestUser(String testUser)
        {
            _testUser = testUser;
        }

        public String getTestPassword()
        {
            return _testPassword;
        }

        public void setTestPassword(String testPassword)
        {
            _testPassword = testPassword;
        }

        public String getProdUser()
        {
            return _prodUser;
        }

        public void setProdUser(String prodUser)
        {
            _prodUser = prodUser;
        }

        public String getPassword()
        {
            return _password;
        }

        public void setPassword(String password)
        {
            _password = password;
        }

        public String getTestDoiPrefix()
        {
            return _testDoiPrefix;
        }

        public void setTestDoiPrefix(String testDoiPrefix)
        {
            _testDoiPrefix = testDoiPrefix;
        }

        public String getDoiPrefix()
        {
            return _doiPrefix;
        }

        public void setDoiPrefix(String doiPrefix)
        {
            _doiPrefix = doiPrefix;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ManageProteomeXchangeCredentials extends FormViewAction<PXCredentialsForm>
    {
        @Override
        public void validateCommand(PXCredentialsForm form, Errors errors)
        {
            String user = form.getUserName();
            String password = form.getPassword();

            if (StringUtils.isBlank(user))
            {
                errors.reject(ERROR_MSG, "User name cannot be blank");
            }

            if (StringUtils.isBlank(password))
            {
                errors.reject(ERROR_MSG, "Password cannot be blank");
            }
        }

        @Override
        public boolean handlePost(PXCredentialsForm form, BindException errors)
        {
            WritablePropertyMap map = PropertyManager.getEncryptedStore().getWritableProperties(ProteomeXchangeService.PX_CREDENTIALS, true);
            map.put(ProteomeXchangeService.PX_USER, form.getUserName());
            map.put(ProteomeXchangeService.PX_PASSWORD, form.getPassword());
            map.save();
            return true;
        }

        @Override
        public URLHelper getSuccessURL(PXCredentialsForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(PXCredentialsForm form)
        {
            ActionURL adminUrl = new ActionURL(PanoramaPublicAdminViewAction.class, getContainer());
            return new HtmlView(
                DIV(
                    "ProteomeXchange credentials saved!",
                    BR(),
                    LinkBuilder.labkeyLink("Back to Panorama Public Admin Console", adminUrl)
                )
            );
        }

        @Override
        public ModelAndView getView(PXCredentialsForm form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
                WritablePropertyMap map = PropertyManager.getEncryptedStore().getWritableProperties(ProteomeXchangeService.PX_CREDENTIALS, false);
                if(map != null)
                {
                    String user = map.get(ProteomeXchangeService.PX_USER);
                    String password = map.get(ProteomeXchangeService.PX_PASSWORD);
                    form.setUserName(user != null ? user : "");
                    form.setPassword(password != null ? password : "");
                }
            }
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/managePxCredentials.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("ProteomeXchange Credentials");
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Set ProteomeXchange Credentials");
        }
    }

    public static class PXCredentialsForm
    {
        private String _userName;
        private String _password;

        public String getUserName()
        {
            return _userName != null ? _userName : "";
        }

        public void setUserName(String userName)
        {
            _userName = userName;
        }

        public String getPassword()
        {
            return _password != null ? _password : "";
        }

        public void setPassword(String password)
        {
            _password = password;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ManageBlueskySettings extends FormViewAction<BlueskySettings>
    {
        @Override
        public void validateCommand(BlueskySettings form, Errors errors)
        {
            if (StringUtils.isBlank(form.getAccount()))
            {
                errors.reject(ERROR_MSG, "Account cannot be blank");
            }
            if (StringUtils.isBlank(form.getPassword()))
            {
                errors.reject(ERROR_MSG, "Password cannot be blank");
            }
            if (StringUtils.isBlank(form.getTestAccount()))
            {
                errors.reject(ERROR_MSG, "Test account cannot be blank");
            }
            if (StringUtils.isBlank(form.getTestAccountPassword()))
            {
                errors.reject(ERROR_MSG, "Password for test account cannot be blank");
            }
            if (StringUtils.isBlank(form.getAuthEndpoint()))
            {
                errors.reject(ERROR_MSG, "Auth URL cannot be blank");
            }
            if (StringUtils.isBlank(form.getPostEndpoint()))
            {
                errors.reject(ERROR_MSG, "Post URL cannot be blank");
            }
            if (StringUtils.isBlank(form.getBlobUploadEndpoint()))
            {
                errors.reject(ERROR_MSG, "Image upload URL cannot be blank");
            }
            if (StringUtils.isBlank(form.getAnnouncementText()))
            {
                errors.reject(ERROR_MSG, "Announcement text cannot be blank");
            }
        }

        @Override
        public boolean handlePost(BlueskySettings form, BindException errors)
        {
            BlueskyApiClient client = BlueskyApiClient.getInstance();
            try
            {
                client.login(form);
            }
            catch (BlueskyException e)
            {
                errors.reject(ERROR_MSG, String.format("Bluesky login failed for the account '%s'. Error was %s",
                        form.getAccount(), e.getMessage()));
                return false;
            }

            try
            {
                client.loginTestAccount(form);
            }
            catch (BlueskyException e)
            {
                errors.reject(ERROR_MSG, String.format("Bluesky login failed for the test account '%s'. Error was %s",
                        form.getTestAccount(), e.getMessage()));
                return false;
            }

            if (!StringUtils.isBlank(form.getHashtags()))
            {
                form.setHashtags(StringUtils.join(form.getHashtagArray(), ", "));
            }
            if (!StringUtils.isBlank(form.getTestHashtags()))
            {
                form.setTestHashtags(StringUtils.join(form.getTestHashtagArray(), ", "));
            }

            String logoFileName;
            List<AttachmentFile> files = getAttachmentFileList();
            AttachmentFile panoramaLogoFile = files.stream().findFirst().orElse(null);
            if (panoramaLogoFile != null)
            {
                MimeType mimeType = new MimeType(panoramaLogoFile.getContentType());
                if (!mimeType.isImage())
                {
                    errors.reject(ERROR_MSG, "Logo is not an image file");
                    return false;
                }
                try
                {
                    logoFileName = PanoramaPublicLogoManager.saveNewDataLogo(panoramaLogoFile, getUser());
                }
                catch (IOException e)
                {
                    errors.reject(ERROR_MSG, "Unable to save logo file. " + e.getMessage());
                    return false;
                }
                form.setImageFileName(logoFileName);
            }
            else if (form.getImageFileName() == null)
            {
                errors.reject(ERROR_MSG, "Logo image file was not uploaded");
                return false;
            }

            BlueskySettingsManager.saveSettings(form);
            return true;
        }

        @Override
        public URLHelper getSuccessURL(BlueskySettings form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(BlueskySettings form)
        {
            ActionURL adminUrl = new ActionURL(PanoramaPublicAdminViewAction.class, getContainer());
            return new HtmlView(
                    DIV("Bluesky settings saved!",
                            BR(),
                            new LinkBuilder("Back to Panorama Public Admin Console").href(adminUrl).build()));
        }

        @Override
        public ModelAndView getView(BlueskySettings form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
                form = BlueskySettingsManager.getSettings();

                if (form.getAuthEndpoint() == null) form.setAuthEndpoint(BlueskySettingsManager.DEFAULT_AUTH_URL);
                if (form.getPostEndpoint() == null) form.setPostEndpoint(BlueskySettingsManager.DEFAULT_POST_URL);
                if (form.getBlobUploadEndpoint() == null) form.setBlobUploadEndpoint(BlueskySettingsManager.DEFAULT_IMAGE_UPLOAD_URL);
                if (form.getAnnouncementText() == null) form.setAnnouncementText("New data available on Panorama Public!");

                // Passwords should not be displayed in the form. Make the user re-enter them.
                form.setPassword(null);
                form.setTestAccountPassword(null);
            }
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/manageBlueskySettings.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Bluesky Settings");
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Manage Bluesky Settings");
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class DownloadPanoramaLogoForBlueskyAction extends BaseDownloadAction<AttachmentForm>
    {
        @Nullable
        @Override
        public Pair<AttachmentParent, String> getAttachment(AttachmentForm form)
        {
            AttachmentParent ap = PanoramaPublicLogoAttachmentParent.get();
            if (ap == null) return null;

            BlueskySettings settings = BlueskySettingsManager.getSettings();
            if (StringUtils.isBlank(settings.getImageFileName()))
            {
                return null;
            }
            Attachment attachment = PanoramaPublicLogoManager.getNewDataLogo(settings.getImageFileName());
            if (attachment != null)
            {
                return new Pair<>(ap, attachment.getName());
            }
            return null;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class DeletePanoramaLogoForBlueskyAction extends FormHandlerAction<Object>
    {
        @Override
        public void validateCommand(Object target, Errors errors)
        {
        }

        @Override
        public boolean handlePost(Object o, BindException errors)
        {
            PanoramaPublicLogoManager.deleteExistingNewDataLogo(getUser());
            BlueskySettingsManager.removeLogoFileName();
            return true;
        }

        @Override
        public URLHelper getSuccessURL(Object o)
        {
            return new ActionURL(ManageBlueskySettings.class, getContainer());
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ManageCatalogEntrySettings extends FormViewAction<ManageCatalogEntryForm>
    {
        @Override
        public ModelAndView getView(ManageCatalogEntryForm form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
                CatalogEntrySettings settings = CatalogEntryManager.getCatalogEntrySettings();
                form.setEnabled(settings.isEnabled());
                if (settings.isEnabled())
                {
                    form.setMaxFileSize(settings.getMaxFileSize());
                    form.setImgWidth(settings.getImgWidth());
                    form.setImgHeight(settings.getImgHeight());
                    form.setMaxTextChars(settings.getMaxTextChars());
                    form.setMaxEntries(settings.getMaxDisplayEntries());
                }
            }
            HtmlView view = new HtmlView(
                DIV(
                    ERRORS(errors),
                    "Settings for Panorama Public data catalog entries", BR(),
                    FORM(at(method, "POST", action, new ActionURL(ManageCatalogEntrySettings.class, getContainer())),
                        TABLE(TBODY(
                            TR(
                                    TD(cl("labkey-form-label"), "Enable Catalog Entries: "),
                                    TD(INPUT(at(type, "checkbox", name, "enabled", checked, form.getEnabled())))
                            ),
                            TR(
                                    TD(cl("labkey-form-label"), "Maximum File Size (bytes): "),
                                    TD(INPUT(at(type, "Text", name, "maxFileSize", value, form.getMaxFileSize())))
                            ),
                            TR(
                                    TD(cl("labkey-form-label"), "Preferred image width (pixels): "),
                                    TD(INPUT(at(type, "Text", name, "imgWidth", value, form.getImgWidth())))
                            ),
                            TR(
                                    TD(cl("labkey-form-label"), "Preferred image height (pixels): "),
                                    TD(INPUT(at(type, "Text", name, "imgHeight", value, form.getImgHeight())))
                            ),
                            TR(
                                    TD(cl("labkey-form-label"), "Character limit for description: "),
                                    TD(INPUT(at(type, "Text", name, "maxTextChars", value, form.getMaxTextChars())))
                            ),
                            TR(
                                    TD(cl("labkey-form-label"), "Maximum entries in slideshow: "),
                                    TD(INPUT(at(type, "Text", name, "maxEntries", value, form.getMaxEntries())))
                            )
                        )),
                            new ButtonBuilder("Save").submit(true).build(),
                            new ButtonBuilder("Cancel").submit(false).href(new ActionURL(PanoramaPublicAdminViewAction.class, getContainer())).build()
                    )
                )
            );
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Catalog Entry Settings");
            return view;
        }

        @Override
        public void validateCommand(ManageCatalogEntryForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(ManageCatalogEntryForm form, BindException errors)
        {
            if (form.getEnabled())
            {
                if (form.getMaxFileSize() == null)
                {
                    errors.reject(ERROR_MSG, "Please enter a value for maximum file size");
                }
                if (form.getImgWidth() == null)
                {
                    errors.reject(ERROR_MSG, "Please enter a value for preferred image width");
                }
                if (form.getImgHeight() == null)
                {
                    errors.reject(ERROR_MSG, "Please enter a value for preferred image height");
                }
                if (form.getMaxTextChars() == null)
                {
                    errors.reject(ERROR_MSG, "Please enter character limit for description");
                }
                if (form.getMaxEntries() == null)
                {
                    errors.reject(ERROR_MSG, "Please enter a value for the maximum catalog entries to be displayed");
                }
            }
            if (errors.hasErrors())
            {
                return false;
            }

            CatalogEntryManager.saveCatalogEntrySettings(form.getEnabled(), form.getMaxFileSize(), form.getImgWidth(),
                    form.getImgHeight(), form.getMaxTextChars(), form.getMaxEntries());

            return true;
        }

        @Override
        public URLHelper getSuccessURL(ManageCatalogEntryForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(ManageCatalogEntryForm form)
        {
            ActionURL adminUrl = new ActionURL(PanoramaPublicAdminViewAction.class, getContainer());
            return new HtmlView(
                DIV("Panorama Public catalog entry settings were saved.",
                    BR(),
                    LinkBuilder.labkeyLink("Back to Panorama Public Admin Console", adminUrl)
                )
            );
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Panorama Public Catalog Settings");
        }
    }

    public static class ManageCatalogEntryForm
    {
        private boolean _enabled;
        private Long _maxFileSize;
        private Integer _imgWidth;
        private Integer _imgHeight;
        private Integer _maxTextChars;
        private Integer _maxEntries;

        public boolean getEnabled()
        {
            return _enabled;
        }

        public void setEnabled(boolean enable)
        {
            _enabled = enable;
        }

        public Long getMaxFileSize()
        {
            return _maxFileSize;
        }

        public void setMaxFileSize(Long maxFileSize)
        {
            _maxFileSize = maxFileSize;
        }

        public Integer getImgWidth()
        {
            return _imgWidth;
        }

        public void setImgWidth(Integer imgWidth)
        {
            _imgWidth = imgWidth;
        }

        public Integer getImgHeight()
        {
            return _imgHeight;
        }

        public void setImgHeight(Integer imgHeight)
        {
            _imgHeight = imgHeight;
        }

        public Integer getMaxTextChars()
        {
            return _maxTextChars;
        }

        public void setMaxTextChars(Integer maxTextChars)
        {
            _maxTextChars = maxTextChars;
        }

        public Integer getMaxEntries()
        {
            return _maxEntries;
        }

        public void setMaxEntries(Integer maxEntries)
        {
            _maxEntries = maxEntries;
        }
    }

    // ------------------------------------------------------------------------
    // END Actions for journal groups.
    // ------------------------------------------------------------------------


    // ------------------------------------------------------------------------
    // BEGIN Action for copying an experiment.
    // ------------------------------------------------------------------------
    @RequiresLogin
    public static class CopyExperimentAction extends FormViewAction<CopyExperimentForm>
    {
        private ActionURL _successURL;
        private ExperimentAnnotations _experiment;
        private Journal _journal;
        private JournalSubmission _journalSubmission;
        private Submission _pendingSubmission;

        @Override
        public void validateCommand(CopyExperimentForm form, Errors errors)
        {
        }

        @Override
        public ModelAndView getView(CopyExperimentForm form, boolean reshow, BindException errors)
        {
            if(!validateAction(form, errors))
            {
                return new SimpleErrorView(errors);
            }

            if(!reshow)
            {
                CopyExperimentForm.setDefaults(form, _experiment, _pendingSubmission);
            }

            if (_pendingSubmission.isPxidRequested())
            {
                var validation = DataValidationManager.getLatestValidation(_experiment.getId(), getContainer());
                if (validation == null)
                {
                    return getStartDataValidationView("A ProteomeXchange ID is requested but no data validation was found. Run a validation job before copying",
                            _experiment, getContainer());
                }
                if (!validation.isComplete())
                {
                    return getDataValidationIncompleteView(validation, false, _experiment, getContainer());
                }
                if (DataValidationManager.isValidationOutdated(validation, _experiment, getUser()))
                {
                    return getStartDataValidationView("Last validation check (Id: " + validation.getId() + ") is outdated. Run a validation job again before copying.",
                            _experiment, getContainer());
                }
            }

            JspView<CopyExperimentBean> view = new JspView<>("/org/labkey/panoramapublic/view/publish/copyExperimentForm.jsp", new CopyExperimentBean(form, _experiment, _journalSubmission), errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Copy Targeted MS Experiment");
            return view;
        }

        private boolean validateAction(CopyExperimentForm form, BindException errors)
        {
            _experiment = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (_experiment == null)
            {
                return false;
            }

            _journal = form.lookupJournal();
            if(_journal == null)
            {
                errors.reject(ERROR_MSG, "Could not find journal with id " + form.getJournalId());
                return false;
            }
            // User initiating the copy must be a member of a journal that was given access
            // to the experiment.
            if (!JournalManager.userHasCopyAccess(_experiment, _journal, getUser()))
            {
                errors.reject(ERROR_MSG,"You do not have permissions to copy this experiment.");
                return false;
            }
            _journalSubmission = SubmissionManager.getJournalSubmission(_experiment.getId(), _journal.getId(), getContainer());
            if (_journalSubmission == null)
            {
                errors.reject(ERROR_MSG,"Could not find a submission request for experiment Id " + _experiment.getId()
                + " and journalId " + _journal.getId() + " in the folder '" + getContainer().getPath() + "'");
                return false;
            }

            _pendingSubmission = _journalSubmission.getPendingSubmission();
            if (_pendingSubmission == null)
            {
                errors.reject(ERROR_MSG,"Could not find a pending submission request for experiment Id " + _experiment.getId()
                        + " and journalId " + _journal.getId());
                return false;
            }
            return true;
        }

        private FileLike getExportFilesDir(Container c)
        {
            FileContentService fcs = FileContentService.get();
            if(fcs != null)
            {
                Path fileRoot = fcs.getFileRootPath(c, FileContentService.ContentType.files);
                if (fileRoot != null)
                {
                    return FileSystemLike.wrapFile(fileRoot.resolve(PipelineService.EXPORT_DIR));
                }
            }
            return null;
        }

        @Override
        public boolean handlePost(CopyExperimentForm form, BindException errors)
        {
            if(!validateAction(form, errors))
            {
                return false;
            }

            if(form.isAssignPxId() && !ExperimentAnnotationsManager.hasProteomicData(_experiment, getUser()))
            {
                errors.reject(ERROR_MSG, "Cannot get a ProteomeXchange ID for small molecule data.");
                return false;
            }

            // Validate the data if a ProteomeXchange ID was requested.
            if (!isDataValid(_experiment, _pendingSubmission, getContainer(), getUser(), errors))
            {
                return false;
            }

            Container parentContainer = form.lookupDestParentContainer();
            if(parentContainer == null)
            {
                errors.reject(ERROR_MSG, "Please select a parent folder.");
                return false;
            }
            if(!parentContainer.hasPermission(getUser(), InsertPermission.class))
            {
                errors.reject(ERROR_MSG, "You do not have permissions to create a new folder in " + parentContainer.getPath());
                return false;
            }

            String destinationFolder = form.getDestContainerName();
            StringBuilder errMessages = new StringBuilder();
            if(!Container.isLegalName(destinationFolder, parentContainer.isRoot(), errMessages))
            {
                errors.reject(ERROR_MSG, "Invalid destination folder name " + destinationFolder + ". " + errMessages);
                return false;
            }

            String previousVersionName = null;
            Submission previousSubmission = _journalSubmission.getLatestCopiedSubmission();
            if (previousSubmission != null)
            {
                // Target folder name is automatically populated in the copy experiment form. Unless the admin making the copy changed the
                // folder name we expect the previous copy of the data to have the same folder name. Rename the old folder so that we can
                // use the same folder name for the new copy.
                previousVersionName = renamePreviousFolder(previousSubmission, destinationFolder, errors);
                if (previousVersionName == null)
                {
                    return false;
                }
            }
            if(ContainerManager.getForPath(parentContainer.getParsedPath().append(destinationFolder)) != null)
            {
                errors.reject(ERROR_MSG, "Destination folder " + destinationFolder + " already exists. Please enter another folder name."
                        + errMessages);
                return false;
            }

            // Create the new target container.
            Container target = ContainerManager.createContainer(parentContainer, destinationFolder, null, null, NormalContainerType.NAME, getUser());

            try{
                PipeRoot root = PipelineService.get().findPipelineRoot(target);
                if (root == null || !root.isValid())
                {
                    throw new NotFoundException("No valid pipeline root found for " + target.getPath());
                }
                ViewBackgroundInfo info = new ViewBackgroundInfo(target, getUser(), getViewContext().getActionURL());

                CopyExperimentPipelineJob job = new CopyExperimentPipelineJob(info, root, _experiment, _journal);
                job.setAssignPxId(form.isAssignPxId());
                job.setUsePxTestDb(form.isUsePxTestDb());
                job.setAssignDoi(form.isAssignDoi());
                job.setUseDataCiteTestApi(form.isUseDataCiteTestApi());
                job.setMoveAndSymlink(form.isMoveAndSymlink());
                job.setReviewerEmailPrefix(form.getReviewerEmailPrefix());
                job.setDeletePreviousCopy(form.isDeleteOldCopy());
                job.setPreviousVersionName(previousVersionName);
                job.setExportTargetPath(getExportFilesDir(target));
                job.setExportSourceContainer(form.getContainer());

                PipelineService.get().queueJob(job);

                _successURL = PageFlowUtil.urlProvider(PipelineStatusUrls.class).urlBegin(target);

                return true;
            }
            catch (PipelineValidationException e){
                return false;
            }
        }

        private String renamePreviousFolder(Submission previousSubmission, String targetContainerName, BindException errors)
        {
            String newPath = null;
            ExperimentAnnotations previousCopy = ExperimentAnnotationsManager.get(previousSubmission.getCopiedExperimentId());
            if (previousCopy != null)
            {
                Container previousContainer = previousCopy.getContainer();
                newPath = previousContainer.getPath();
                if (targetContainerName.equals(previousContainer.getName()))
                {
                    try (DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
                    {
                        Integer version = previousCopy.getDataVersion();
                        if (version == null)
                        {
                            errors.reject(ERROR_MSG, "Previous experiment copy (Id: " + previousCopy.getId() + ") does not have a version. " +
                                    "Cannot rename previous folder.");
                            return null;
                        }
                        // Rename the container where the old copy lives so that the same folder name can be used for the new copy.
                        String newName = previousContainer.getName() + " V." + version;
                        if (ContainerManager.getChild(previousContainer.getParent(), newName) != null)
                        {
                            errors.reject(ERROR_MSG, "Cannot rename previous folder to '" + newName + "'. A folder with that name already exists.");
                            return null;
                        }
                        ContainerManager.rename(previousContainer, getUser(), newName);

                        newPath = FileContentService.get().getFileRoot(previousContainer.getParent()) + File.separator + newName;
                        transaction.commit();
                    }
                }
            }
            return newPath;
        }

        private ValidEmail getValidEmail(String email, String errMsg, BindException errors)
        {
            try
            {
                return new ValidEmail(email);
            }
            catch (ValidEmail.InvalidEmailException e)
            {
                errors.reject(ERROR_MSG, errMsg + ". " + e.getMessage());
            }
            return null;
        }

        @Override
        public URLHelper getSuccessURL(CopyExperimentForm copyExperimentForm)
        {
            return _successURL;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Copy Experiment");
        }
    }

    public static class CopyExperimentBean
    {
        private final CopyExperimentForm _form;
        private final ExperimentAnnotations _expAnnotations;
        private final JournalSubmission _journalSubmission;

        public CopyExperimentBean(CopyExperimentForm form, ExperimentAnnotations expAnnotations, JournalSubmission journalSubmission)
        {
            _form = form;
            _expAnnotations = expAnnotations;
            _journalSubmission = journalSubmission;
        }

        public CopyExperimentForm getForm()
        {
            return _form;
        }

        public ExperimentAnnotations getExpAnnotations()
        {
            return _expAnnotations;
        }

        public JournalSubmission getJournalSubmission()
        {
            return _journalSubmission;
        }
    }

    public static class CopyExperimentForm extends ExperimentIdForm
    {
        private int _journalId;
        private String _destContainerName;
        private Integer _destParentContainerId;
        private String _reviewerEmailPrefix;
        private boolean _assignPxId;
        private boolean _usePxTestDb; // Use the test database for getting a PX ID if true
        private boolean _assignDoi;
        private boolean _useDataCiteTestApi;

        private boolean _moveAndSymlink;
        private boolean _deleteOldCopy;

        static void setDefaults(CopyExperimentForm form, ExperimentAnnotations sourceExperiment, Submission currentSubmission)
        {
            if (currentSubmission.isKeepPrivate())
            {
                form.setReviewerEmailPrefix(PANORAMA_REVIEWER_PREFIX);
            }

            form.setAssignPxId(currentSubmission.isPxidRequested());
            form.setUsePxTestDb(false);

            form.setAssignDoi(true);
            form.setMoveAndSymlink(true);
            form.setUseDataCiteTestApi(false);

            Container sourceExptContainer = sourceExperiment.getContainer();
            Container project = sourceExptContainer.getProject();
            // Project names on PanoramaWeb can be like: U. of Washington - MacCoss Lab
            // On Panorama Public we want to create a folder: U. of Washington MacCoss Lab - <name of folder being copied>
            // Remove hyphen and any extra spaces from project name .
            String projectName = project != null ? StringUtils.normalizeSpace(project.getName().replaceAll("-", "")) : "";
            form.setDestContainerName(projectName + " - " + sourceExptContainer.getName());
        }

        public int getJournalId()
        {
            return _journalId;
        }

        public void setJournalId(int journalId)
        {
            _journalId = journalId;
        }

        public Journal lookupJournal()
        {
            return JournalManager.getJournal(getJournalId());
        }

        public String getDestContainerName()
        {
            return _destContainerName;
        }

        public void setDestContainerName(String destContainerName)
        {
            _destContainerName = destContainerName;
        }

        public Integer getDestParentContainerId()
        {
            return _destParentContainerId;
        }

        public void setDestParentContainerId(Integer destParentContainerId)
        {
            _destParentContainerId = destParentContainerId;
        }

        public Container lookupDestParentContainer()
        {
            return _destParentContainerId != null ? ContainerManager.getForRowId(_destParentContainerId) : null;
        }

        @Override
        public ActionURL getReturnActionURL()
        {
            ActionURL result;
            try
            {
                result = super.getReturnActionURL();
                if (result != null)
                {
                    return result;
                }
            }
            catch (Exception e)
            {
                // Bad URL -- fall through
            }

            // Bad or missing returnUrl -- go to experiment annotation details
            Container c = HttpView.currentContext().getContainer();
            return PanoramaPublicController.getViewExperimentDetailsURL(getId(), c);
        }

        public String getReviewerEmailPrefix()
        {
            return _reviewerEmailPrefix;
        }

        public void setReviewerEmailPrefix(String reviewerEmailPrefix)
        {
            _reviewerEmailPrefix = reviewerEmailPrefix;
        }

        public boolean isAssignPxId()
        {
            return _assignPxId;
        }

        public void setAssignPxId(boolean assignPxId)
        {
            _assignPxId = assignPxId;
        }

        public boolean isUsePxTestDb()
        {
            return _usePxTestDb;
        }

        public void setUsePxTestDb(boolean usePxTestDb)
        {
            _usePxTestDb = usePxTestDb;
        }

        public boolean isAssignDoi()
        {
            return _assignDoi;
        }

        public void setAssignDoi(boolean assignDoi)
        {
            _assignDoi = assignDoi;
        }

        public boolean isUseDataCiteTestApi()
        {
            return _useDataCiteTestApi;
        }

        public void setUseDataCiteTestApi(boolean useDataCiteTestApi)
        {
            _useDataCiteTestApi = useDataCiteTestApi;
        }

        public boolean isMoveAndSymlink()
        {
            return _moveAndSymlink;
        }

        public void setMoveAndSymlink(boolean moveAndSymlink)
        {
            _moveAndSymlink = moveAndSymlink;
        }

        public boolean isDeleteOldCopy()
        {
            return _deleteOldCopy;
        }

        public void setDeleteOldCopy(boolean deleteOldCopy)
        {
            _deleteOldCopy = deleteOldCopy;
        }
    }

    public static class ExperimentIdForm extends IdForm
    {
        public ExperimentAnnotations lookupExperiment()
        {
            return ExperimentAnnotationsManager.get(getId());
        }
    }

    private static boolean isDataValid(ExperimentAnnotations experimentAnnotations, Submission submission, Container container, User user, Errors errors)
    {
        if(submission.isPxidRequested())
        {
            return isDataValid(experimentAnnotations, submission.isIncompletePxSubmission(), container, user, errors);
        }
        return true;
    }

    private static boolean isDataValid(ExperimentAnnotations experimentAnnotations, boolean incompleteSubmission, Container container, User user, Errors errors)
    {
        var validation = DataValidationManager.getLatestValidation(experimentAnnotations.getId(), container);
        return isDataValid(experimentAnnotations, validation, incompleteSubmission, user, errors);
    }

    private static boolean isDataValid(ExperimentAnnotations experimentAnnotations, DataValidation validation, boolean incompleteSubmission, User user, Errors errors)
    {
        if (validation == null)
        {
            errors.reject(ERROR_MSG, "A ProteomeXchange ID was requested but no data validation row was found.");
        }
        else if (validation.getStatus() == null)
        {
            errors.reject(ERROR_MSG, "Data validation Id " + validation.getId() + " does not have a PX status.");
        }
        else if (DataValidationManager.isValidationOutdated(validation, experimentAnnotations, user))
        {
            errors.reject(ERROR_MSG, "Data validation Id " + validation.getId() + " is outdated. Data validation must be run again before copying.");
        }
        else if (validation.getStatus().invalidSubmission())
        {
            errors.reject(ERROR_MSG, "A ProteomeXchange ID was requested.  But the data is not valid for a ProteomeXchange submission");
        }
        else if (!incompleteSubmission && validation.getStatus().incompleteSubmission())
        {
            errors.reject(ERROR_MSG, "Data is not valid for a \"complete\" ProteomeXchange submission.");
        }
        else
        {
            return true;
        }
        return false;
    }

    public static HtmlView getStartDataValidationView(String message, ExperimentAnnotations experimentAnnotations, Container container)
    {
        var url = new ActionURL(DataValidationCheckAction.class, container).addParameter("id", experimentAnnotations.getId());
        return new HtmlView(DIV(DIV(at(style, "margin-bottom:15px;"), message), new ButtonBuilder("Validate Data").href(url).build()));
    }

    // ------------------------------------------------------------------------
    // END Action for copying an experiment.
    // ------------------------------------------------------------------------

    // ------------------------------------------------------------------------
    // BEGIN Action for publishing an experiment (provide copy access to a journal)
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminPermission.class)
    public static class PublishExperimentAction extends FormViewAction<PublishExperimentForm>
    {
        ExperimentAnnotations _experimentAnnotations;
        Journal _journal;
        DataValidation _dataValidation;
        private boolean _doConfirm = false;

        @Override
        public ModelAndView getView(PublishExperimentForm form, boolean reshow, BindException errors)
        {
            if (reshow)
            {
                if(_doConfirm)
                {
                    // Could extend ConfirmAction but it does not allow setting a cancel URL. It takes a cancel
                    // text but generates a back button.  We would rather go back to the folder home page.
                    return getConfirmView(form, errors);
                }
                else
                {
                    // Show the form with the errors
                    return getPublishFormView(form, _experimentAnnotations, errors, false);
                }
            }
            else
            {
                // Handle GET request
                if (!validateGetRequest(form, errors))
                {
                    return new SimpleErrorView(errors);
                }
                checkForValidation(_experimentAnnotations, form);
                checkIfResubmit(_experimentAnnotations, form, errors);
                if (errors.hasErrors())
                {
                    return new SimpleErrorView(errors);
                }

                return getView(form, errors);
            }
        }

        private ModelAndView getView(PublishExperimentForm form, BindException errors)
        {
            if(form.isDoSubfolderCheck())
            {
                List<Container> allSubfolders = getAllSubfolders(_experimentAnnotations.getContainer());
                List<Container> hiddenFolders = getHiddenFolders(allSubfolders, getUser());
                if(!_experimentAnnotations.isIncludeSubfolders() && !allSubfolders.isEmpty())
                {
                    // Experiment is not configured to include subfolders but there are subfolders.
                    ActionURL skipSubfolderCheckUrl = getViewContext().getActionURL().clone();
                    skipSubfolderCheckUrl.addParameter("doSubfolderCheck", "false");
                    if(hiddenFolders.isEmpty())
                    {
                        // Return a view to make the user confirm their intention to include / exclude subfolders from the experiment.
                        return getConfirmIncludeSubfoldersView(_experimentAnnotations, allSubfolders, skipSubfolderCheckUrl);
                    }
                    else
                    {
                        // There are subfolders where the user does not have read permissions. Subfolders can only be included if the
                        // user has read permissions in all of them. Return a view that lets them with go back to the folder home page
                        // or continue with the submission without including subfolders.
                        return getNoPermsInSubfoldersView(_experimentAnnotations, hiddenFolders, skipSubfolderCheckUrl);
                    }
                }
                else if(_experimentAnnotations.isIncludeSubfolders() && !hiddenFolders.isEmpty())
                {
                    // Experiment is already configured to include subfolders but there are subfolders where this user does
                    // not have read permissions.
                    return getExperimentIncludesHiddenFoldersView(_experimentAnnotations, hiddenFolders);
                }
            }

            // Do not allow submitting a library folder with conflicts.  This check is also done on any library sub-folders
            // if the experiment is configured to include subfolders.
            Container libraryFolderWithConflicts = getLibraryFolderWithConflicts(getUser(), _experimentAnnotations);
            if(libraryFolderWithConflicts != null)
            {
                errors.reject(ERROR_MSG, String.format("The chromatogram library folder '%s' has conflicts. Please resolve the conflicts before submitting.",
                        libraryFolderWithConflicts.getName()));
                return new SimpleErrorView(errors);
            }

            // Ensure that there is at least one Skyline document in submission.
            if (!hasSkylineDocs(_experimentAnnotations))
            {
                errors.reject(ERROR_MSG, "There are no Skyline documents included in this experiment.  " +
                        "Please upload one or more Skyline documents to proceed with the submission request.");
                return new SimpleErrorView(errors);
            }

            // For Panorama Public we will require that users import .sky.zip files. The code allows importing .sky files.
            // This may be OK for template documents that do not have any imported chromatograms but they should be rare on Panorama.
            // Most documents should have chromatogram data (.skyd files in the .sky.zip archive)
            List<ITargetedMSRun> notSkyZipRuns = getNotSkyZipRuns(_experimentAnnotations);
            if (!notSkyZipRuns.isEmpty())
            {
                return new HtmlView(DIV("The following Skyline documents are incomplete. " +
                                "Please upload the complete Skyline ZIP archive (.sky.zip file) by using the 'Upload to Panorama' button or menu in Skyline.",
                        UL(notSkyZipRuns.stream().map(run-> LI(run.getFileName()))),
                        BR(),
                        DIV(getBackToFolderButton(getContainer()))
                ));
            }

            // Require that the users selected as the submitter and lab head have first and last names in their account details
            if(userInfoIncomplete(_experimentAnnotations, errors))
            {
                return getAccountInfoIncompleteView(errors);
            }

            // PX validation is not required for small molecule data since ProteomeXchange accepts only proteomic data
            boolean hasProteomicData = ExperimentAnnotationsManager.hasProteomicData(_experimentAnnotations, getUser());
            if (!hasProteomicData)
            {
                form.setGetPxid(false); // We cannot assign a ProteomeXchange ID if the experiment does not contain any proteomic data
            }
            boolean validateForPx = hasProteomicData && form.isGetPxid();
            MissingMetadata missingMetadata = DataValidationManager.getMissingExperimentMetadataFields(_experimentAnnotations, validateForPx);
            if (missingMetadata.count() > 0)
            {
                return getMissingMetadataView(_experimentAnnotations, missingMetadata, validateForPx, errors);
            }

            if (validateForPx)
            {
                if (form.getValidationId() == null)
                {
                    var validation = DataValidationManager.getLatestValidation(_experimentAnnotations.getId(), getContainer());
                    if (validation != null && validation.isComplete() && !DataValidationManager.isValidationOutdated(validation, _experimentAnnotations, getUser()))
                    {
                        // Redirect to validation status page
                        throw new RedirectException(getPxValidationStatusUrl(_experimentAnnotations.getId(),
                                validation.getId(), _experimentAnnotations.getContainer()));
                    }
                }
                else
                {
                    _dataValidation = DataValidationManager.getValidation(form.getValidationId(), getContainer());
                    if (_dataValidation == null)
                    {
                        errors.reject(ERROR_MSG, "Could not find a data validation row for Id " + form.getValidationId());
                        return new SimpleErrorView(errors);
                    }
                    if (!_dataValidation.isComplete())
                    {
                        return getDataValidationIncompleteView(_dataValidation, true, _experimentAnnotations, getContainer());
                    }
                    if (!DataValidationManager.isLatestValidation(_dataValidation, getContainer()))
                    {
                        errors.reject(ERROR_MSG, "Data validation with Id " + _dataValidation.getId() + " is not the latest validation.");
                        return new SimpleErrorView(errors);
                    }
                    if (DataValidationManager.isValidationOutdated(_dataValidation, _experimentAnnotations, getUser()))
                    {
                        return getStartValidationView("Data validation is outdated.");
                    }

                    // Validation is complete and current. Show the form.
                    return getPublishFormView(form, _experimentAnnotations, errors);
                }
                return getStartValidationView();
            }
            else
            {
                // ProteomeXchange validation is not required because this is small molecule data OR the submitter chose to not get a ProteomeXchange Id
                return getPublishFormView(form, _experimentAnnotations, errors);
            }
        }

        protected void checkForValidation(ExperimentAnnotations experimentAnnotations, PublishExperimentForm form)
        {
            DataValidation validation;
            if (form.getValidationId() != null)
            {
                validation = DataValidationManager.getValidation(form.getValidationId(), getContainer());
            }
            else
            {
                validation = DataValidationManager.getLatestValidation(experimentAnnotations.getId(), experimentAnnotations.getContainer());
            }
            if (validation != null && DataValidationManager.isPipelineJobRunning(validation))
            {
                throw new RedirectException(getPxValidationStatusUrl(_experimentAnnotations.getId(),
                        validation.getId(), _experimentAnnotations.getContainer()));
            }
        }

        protected void checkIfResubmit(ExperimentAnnotations experimentAnnotations, PublishExperimentForm form, Errors errors)
        {
            JournalSubmission js = SubmissionManager.getNewestJournalSubmission(experimentAnnotations);
            if (js != null)
            {
                var latestSubmission = js.getLatestSubmission();
                if (latestSubmission != null)
                {
                    if (latestSubmission.isPending() && !form.isUpdate())
                    {
                        errors.reject(ERROR_MSG, "A submission is currently pending. Expected a submission update request.");
                    }
                    if (latestSubmission.hasCopy() && !form.isResubmit())
                    {
                        errors.reject(ERROR_MSG, "The latest submission request was copied. Expected a resubmit request.");
                    }
                }
            }
        }

        private static List<ITargetedMSRun> getNotSkyZipRuns(@NotNull ExperimentAnnotations expAnnot)
        {
            TargetedMSService service = TargetedMSService.get();
            if (service != null)
            {
                Set<Container> expContainers = expAnnot.isIncludeSubfolders() ? ContainerManager.getAllChildren(expAnnot.getContainer())
                        : Collections.singleton(expAnnot.getContainer());
                List<ITargetedMSRun> allRuns = new ArrayList<>();
                for (Container container: expContainers)
                {
                    allRuns.addAll(service.getRuns(container));
                }
                return allRuns.stream().filter(run -> run.getFileName().endsWith(".sky")).collect(Collectors.toList());
            }
            return Collections.emptyList();
        }

        @NotNull
        protected HtmlView getStartValidationView()
        {
            return getStartValidationView(null, true);
        }

        @NotNull
        private HtmlView getStartValidationView(String message)
        {
            return getStartValidationView(DIV(message));
        }

        @NotNull
        protected HtmlView getStartValidationView(DOM.Renderable message)
        {
            return getStartValidationView(message, true);
        }

        @NotNull
        protected HtmlView getStartValidationView(DOM.Renderable message, boolean forSubmit)
        {
            return PanoramaPublicController.getStartValidationView(message, forSubmit, _experimentAnnotations, getContainer(),
                    getViewContext().getActionURL());
        }

        private Container getLibraryFolderWithConflicts(User user, ExperimentAnnotations exptAnnotations)
        {
            List<Container> containers = exptAnnotations.isIncludeSubfolders() ?
                    ContainerManager.getAllChildren(exptAnnotations.getContainer(), user)
                    : Collections.singletonList(exptAnnotations.getContainer());

            for(Container container: containers)
            {
                TargetedMSService.FolderType folderType = TargetedMSService.get().getFolderType(container);
                if(isLibraryFolder(folderType) && ChromLibStateManager.getConflictCount(user, container, folderType) > 0)
                {
                    return container;
                }
            }
            return null;
        }

        private HtmlView getConfirmIncludeSubfoldersView(ExperimentAnnotations expAnnotations, List<Container> allSubfolders, ActionURL skipSubfolderCheckUrl)
        {
            ActionURL includeSubfoldersUrl = new ActionURL(IncludeSubFoldersInExperimentAction.class, _experimentAnnotations.getContainer())
                    .addParameter("id", expAnnotations.getId())
                    .addReturnUrl(skipSubfolderCheckUrl);
            HtmlView confirmView = new HtmlView(DIV("Would you like to include data from the following subfolders in the experiment?",
                    getSubfolderListHtml(expAnnotations.getContainer(), allSubfolders),
                    new ButtonBuilder("Include Subfolders and Continue").href(includeSubfoldersUrl).usePost().build(),
                    HtmlString.NBSP,
                    getSkipSubfoldersAndContinueButton(skipSubfolderCheckUrl)));

            confirmView.setTitle("Confirm Include Subfolders");
            confirmView.setFrame(WebPartView.FrameType.PORTAL);
            return confirmView;
        }

        private HtmlView getNoPermsInSubfoldersView(ExperimentAnnotations expAnnotations, List<Container> hiddenSubfolders,  ActionURL skipSubfolderCheckUrl)
        {
            return new HtmlView(DIV("This folder has the following subfolders in which you do not have read permissions: ",
                    getSubfolderListHtml(expAnnotations.getContainer(), hiddenSubfolders),
                    "If you want to include data from subfolders in this experiment " +
                            "please contact the folder or project administrator to give you the required permissions. " +
                            "Otherwise, click the \"Skip Subfolders And Continue\" button below.",
                    BR(),
                    DIV(at(style, "margin-top:10px;"),
                            getBackToFolderButton(expAnnotations.getContainer()),
                            HtmlString.NBSP,
                            getSkipSubfoldersAndContinueButton(skipSubfolderCheckUrl))));
        }

        private ModelAndView getExperimentIncludesHiddenFoldersView(ExperimentAnnotations expAnnotations, List<Container> hiddenSubfolders)
        {
            return new HtmlView(DIV("This experiment is configured to include subfolders but you do not have read permissions in the following folders:",
                    getSubfolderListHtml(expAnnotations.getContainer(), hiddenSubfolders),
                    "Read permissions are required in all subfolders to include data from subfolders in a submission request. " +
                            "Please contact the folder or project administrator to give you the required permissions " +
                            " or exclude subfolders from the experiment before submitting.",
                    BR(),
                    DIV(at(style, "margin-top:10px;"), getBackToFolderButton(expAnnotations.getContainer()),
                            HtmlString.NBSP,
                            getExcludeSubfoldersButton(expAnnotations).build())));
        }

        @NotNull
        private ButtonBuilder.Button getBackToFolderButton(Container container)
        {
            return new ButtonBuilder("Back to Folder").href(PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(container)).build();
        }

        @NotNull
        private ButtonBuilder.Button getSkipSubfoldersAndContinueButton(ActionURL skipSubfolderCheckUrl)
        {
            return new ButtonBuilder("Skip Subfolders and Continue").href(skipSubfolderCheckUrl).build();
        }

        private HtmlView getAccountInfoIncompleteView(BindException errors)
        {
            return new HtmlView("Incomplete Account Information",
                    DIV(ERRORS(errors),
                            DIV(at(style, "margin-top:10px; margin-bottom:10px;"),
                                    "Users can update their account information by clicking the user icon (",
                                    SPAN(at(style, "padding:5px;"), LK.FA("user")),
                                    ") in the top right corner of the page and selecting \"My Account\" from the menu."),
                            BR(),
                            getBackToFolderButton(getContainer())));
        }

        private boolean userInfoIncomplete(ExperimentAnnotations experimentAnnotations, BindException errors)
        {
            checkAccountInfo(experimentAnnotations.getSubmitterUser(), "data submitter", errors);
            checkAccountInfo(experimentAnnotations.getLabHeadUser(), "lab head", errors);
            return errors.getErrorCount() > 0;
        }

        private void checkAccountInfo(User user, String userType, BindException errors)
        {
            if(user != null)
            {
                boolean noFirst = StringUtils.isBlank(user.getFirstName());
                boolean noLast = StringUtils.isBlank(user.getLastName());
                if (noFirst || noLast)
                {
                    String message = (noFirst && noLast) ? "First and last names " : (noFirst ? "First name " : "Last name ");
                    message += "missing for " + userType + ": " + user.getEmail();
                    errors.reject(ERROR_MSG, message);
                }
            }
        }

        boolean validateGetRequest(PublishExperimentForm form, BindException errors)
        {
            _experimentAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            return _experimentAnnotations != null;
        }

        @NotNull
        protected ModelAndView getMissingMetadataView(ExperimentAnnotations expAnnotations, MissingMetadata missingMedata, boolean pxSubmission, BindException errors)
        {
            return getMissingMetadataView(new MissingMetadataBean(expAnnotations, pxSubmission, missingMedata), "Missing Metadata in Submission Request", errors);
        }

        @NotNull ModelAndView getMissingMetadataView(MissingMetadataBean missingMetadataBean, String viewTitle, BindException errors)
        {
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/missingMetadata.jsp", missingMetadataBean, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle(viewTitle);
            return view;
        }

        protected WebPartView getPublishFormView(PublishExperimentForm form, ExperimentAnnotations exptAnnotations, BindException errors)
        {
            return getPublishFormView(form, exptAnnotations, errors, true);
        }

        private JspView getPublishFormView(PublishExperimentForm form, ExperimentAnnotations exptAnnotations, BindException errors, boolean populateForm)
        {
            if (populateForm)
            {
                populateForm(form, exptAnnotations);
            }
            PublishExperimentFormBean bean = new PublishExperimentFormBean(form, JournalManager.getJournals(), Arrays.asList(DataLicense.values()), exptAnnotations);
            JspView<PublishExperimentFormBean> view = new JspView<>("/org/labkey/panoramapublic/view/publish/publishExperimentForm.jsp", bean, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle(getFormViewTitle(form.lookupJournal().getName()));
            return view;
        }

        void populateForm(PublishExperimentForm form, ExperimentAnnotations exptAnnotations)
        {
            form.setId(exptAnnotations.getId());
            form.setShortAccessUrl(generateRandomUrl(RANDOM_URL_SIZE));
            List<Journal> journals = JournalManager.getJournals();
            if (journals.isEmpty())
            {
                throw new NotFoundException("Could not find any journals.");
            }
            form.setJournalId(journals.getFirst().getId()); // This is "Panorama Public" on panoramaweb.org

            form.setDataLicense(DataLicense.defaultLicense().name()); // CC BY 4.0 is default license
            form.setKeepPrivate(true);
            if (_dataValidation != null)
            {
                form.setIncompletePxSubmission(_dataValidation.getStatus().incompleteSubmission());
            }
        }

        private static String generateRandomUrl(int length)
        {
            ShortURLService shortUrlService = ShortURLService.get();
            while(true)
            {
                String random = RandomStringUtils.randomAlphanumeric(length);
                ShortURLRecord shortURLRecord = shortUrlService.resolveShortURL(random);
                if(shortURLRecord == null)
                {
                    return random;
                }
            }
        }

        String getFormViewTitle(String journalName)
        {
            return "Submission Request to " + journalName;
        }

        ModelAndView getConfirmView(PublishExperimentForm form, BindException errors)
        {
            setTitle(getConfirmViewTitle());
            PanoramaPublicRequest bean = new PanoramaPublicRequest();
            bean.setExperimentAnnotations(_experimentAnnotations);
            bean.setJournal(_journal);
            bean.setForm(form);

            JspView<PanoramaPublicRequest> confirmView = new JspView<>("/org/labkey/panoramapublic/view/publish/confirmSubmit.jsp", bean, errors);
            confirmView.setTitle(getConfirmViewTitle());
            return confirmView;
        }

        String getConfirmViewTitle()
        {
            return "Confirm submission request To " + _journal.getName();
        }

        @Override
        public void validateCommand(PublishExperimentForm form, Errors errors)
        {
            _experimentAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);

            if(_experimentAnnotations == null)
            {
                return;
            }

            _journal = form.lookupJournal();
            if(_journal == null)
            {
                errors.reject(ERROR_MSG, "Could not find a journal with Id " + form.getJournalId());
            }

            if (form.isGetPxid())
            {
                if (form.getValidationId() == null)
                {
                    errors.reject(ERROR_MSG, "A ProteomeXchange Id was requested but a data validation Id was not found in the request.");
                }
                else
                {
                    _dataValidation = DataValidationManager.getValidation(form.getValidationId(), getContainer());
                    if (_dataValidation == null)
                    {
                        errors.reject(ERROR_MSG, "Could not find a data validation row for Id " + form.getValidationId());
                    }
                    else if (!DataValidationManager.isLatestValidation(_dataValidation, getContainer()))
                    {
                        errors.reject(ERROR_MSG, String.format("Data validation Id %d is not the latest validation in the folder '%s'.",
                                _dataValidation.getId(), getContainer().getPath()));
                    }
                    else
                    {
                        isDataValid(_experimentAnnotations, _dataValidation, form.isIncompletePxSubmission(), getUser(), errors);
                    }
                }
            }
            if(errors.getErrorCount() > 0)
            {
                return;
            }

            validateForm(form, errors);
        }

        void validateForm(PublishExperimentForm form, Errors errors)
        {
            validateJournal(errors, _experimentAnnotations, _journal);

            // Validate the short access url.
            if(!StringUtils.isBlank(form.getShortAccessUrl()))
            {
                validateShortAccessUrl(form, errors);
            }
            else
            {
                errors.reject(ERROR_MSG, "Please enter a permanent link.");
            }

            if (_experimentAnnotations.isIncludeSubfolders())
            {
                // Make sure that there is only one experiment in the container tree rooted at this folder.
                List<ExperimentAnnotations> expAnnotations = ExperimentAnnotationsManager.getAllExperiments(_experimentAnnotations.getContainer(), getUser());
                if(expAnnotations.size() > 1)
                {
                    errors.reject(ERROR_MSG, "There are multiple experiments in this folder and its subfolders. " +
                            "The experiment you want to submit should be the only experiment defined in a folder and its subfolders.");
                }
            }

            // Check the lab head fields.  They should either all be blank or all filled
            if(!((StringUtils.isBlank(form.getLabHeadName()) && StringUtils.isBlank(form.getLabHeadEmail()) && StringUtils.isBlank(form.getLabHeadAffiliation()))))
            {
                if(StringUtils.isBlank(form.getLabHeadName()))
                {
                    errors.reject(ERROR_MSG,"Please enter a Lab Head Name.");
                }
                if(StringUtils.isBlank(form.getLabHeadEmail()))
                {
                    errors.reject(ERROR_MSG,"Please enter a Lab Head Email");
                }
                else
                {
                    EmailValidator validator = EmailValidator.getInstance();
                    if(!validator.isValid(form.getLabHeadEmail()))
                    {
                        errors.reject(ERROR_MSG,"Lab Head Email is invalid. Please enter a valid email address.");
                    }
                }
                if(StringUtils.isBlank(form.getLabHeadAffiliation()))
                {
                    errors.reject(ERROR_MSG,"Please enter a Lab Head Affiliation");
                }
            }
        }

        @Override
        public boolean handlePost(PublishExperimentForm form, BindException errors) throws Exception
        {
            if(!form.isRequestConfirmed())
            {
                _doConfirm = true;
                return false;
            }
            return doUpdates(form, errors);
        }

        boolean doUpdates(PublishExperimentForm form, BindException errors) throws ValidationException
        {
            // Create a short copy URL.
            assignShortCopyUrl(form);

            try
            {
                try(DbScope.Transaction transaction = PanoramaPublicSchema.getSchema().getScope().ensureTransaction())
                {
                    JournalManager.setupJournalAccess(_experimentAnnotations, _journal, getUser());

                    PanoramaPublicRequest request = new PanoramaPublicRequest(_experimentAnnotations, _journal, form);
                    // Save the short access URL
                    ActionURL accessUrl = PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_experimentAnnotations.getContainer());
                    ShortURLRecord accessUrlRecord = JournalManager.saveShortURL(accessUrl, request.getShortAccessUrl(), _journal, getUser());

                    // Save the short copy URL.
                    ActionURL copyUrl = PanoramaPublicController.getCopyExperimentURL(_experimentAnnotations.getId(), _journal.getId(), _experimentAnnotations.getContainer());
                    ShortURLRecord copyUrlRecord = JournalManager.saveShortURL(copyUrl, request.getShortCopyUrl(), null, getUser());

                    JournalSubmission js = SubmissionManager.createNewSubmission(request, accessUrlRecord, copyUrlRecord, getUser());
                    // Create notifications
                    PanoramaPublicNotification.notifyCreated(_experimentAnnotations, _journal, js.getJournalExperiment(), js.getLatestSubmission(), getUser());

                    transaction.commit();
                }
            }
            catch(ValidationException | UnauthorizedException e)
            {
                errors.reject(ERROR_MSG, e.getMessage());
                return false;
            }

            return true;
        }

        @Override
        public ModelAndView getSuccessView(PublishExperimentForm form)
        {
            setTitle(getSuccessViewTitle());
            String journal = _journal.getName();
            ActionURL returnUrl = PanoramaPublicController.getViewExperimentDetailsURL(_experimentAnnotations.getId(), getContainer());

            String dataPrivate = "";
            if(form.isKeepPrivate())
            {
                dataPrivate = "Your data on " + journal + " will be kept private";
                dataPrivate += form.isResubmit() ? ". The reviewer account details will be the same before." : " and reviewer account details will be included in the confirmation email.";
            }

            String pxdAssigned = "";
            if(form.isGetPxid())
            {
                pxdAssigned = form.isResubmit() ? "The ProteomeXchange ID assigned to the data will remain the same as before."
                        : "A ProteomeXchange ID will be requested for your data and included in the confirmation email.";
            }

            HtmlView view = new HtmlView(DIV(getSuccessViewText() + " We will send you a confirmation email once your data has been copied.  This can take upto a week.",
                    DIV(dataPrivate),
                    DIV(pxdAssigned),
                    BR(), BR(),
                    LinkBuilder.labkeyLink("Back to Experiment Details", returnUrl)
            ));

            view.setTitle(getSuccessViewTitle());
            return view;
        }

        String getSuccessViewTitle()
        {
            return "Request submitted to " + _journal.getName();
        }

        String getSuccessViewText()
        {
            return "Thank you for submitting your data to " + _journal.getName() + "!";
        }

        @Override
        public URLHelper getSuccessURL(PublishExperimentForm form)
        {
            return null;
        }

        void validateJournal(Errors errors, ExperimentAnnotations experiment, Journal journal)
        {
            if(JournalManager.journalHasAccess(journal, experiment))
            {
                errors.reject(ERROR_MSG, "\"" + journal.getName() + "\" already has access to this experiment. Please select another publication target." );
            }
        }

        void validateShortAccessUrl(PublishExperimentForm form, Errors errors)
        {
            validateShortUrl(form.getShortAccessUrl(), errors);
        }

        private void validateShortUrl(String shortUrl, Errors errors)
        {
            ShortURLService shortUrlService = ShortURLService.get();
            try
            {
                shortUrl = shortUrlService.validateShortURL(shortUrl);

                ShortURLRecord shortURLRecord = shortUrlService.resolveShortURL(shortUrl);
                if(shortURLRecord != null)
                {
                    errors.reject(SpringActionController.ERROR_MSG, "Short URL is already in use " + "'" + shortUrl + "'. "
                            + "Please use a different short URL.");
                }
            }
            catch(ValidationException e)
            {
                errors.reject(SpringActionController.ERROR_MSG, "Invalid short URL. " + e.getMessage());
            }
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Submit Experiment");
        }
    }

    @NotNull
    private static HtmlView getStartValidationView(@Nullable DOM.Renderable message, boolean forSubmit,
                                                   ExperimentAnnotations experimentAnnotations, Container container,
                                                   @Nullable ActionURL submitUrl)
    {
        var componentList = new ArrayList<DOM.Renderable>();
        if (message != null)
        {
            componentList.add(DIV(at(style, "margin-bottom:10px;"), message));
        }
        componentList.add(DIV(at(style, "margin-bottom:10px;"), "Click the button to start data validation.",
                SPAN(at(style, "margin-left:10px;"),
                        getStartDataValidationButton(experimentAnnotations, container, "Validate Data for ProteomeXchange", null, forSubmit).build())));

        if (forSubmit && submitUrl != null)
        {
            ActionURL noPxSubmissionUrl = submitUrl.clone().replaceParameter("getPxid", "false");
            componentList.add(DIV(
                at(style, "margin-bottom:10px;"), "If you do not want a ProteomeXchange ID click the link to ",
                LinkBuilder.labkeyLink("Submit without a ProteomeXchange ID", noPxSubmissionUrl)
            ));
        }
        componentList.add(DIV(at(style, "top-bottom:10px;"), new ButtonBuilder("Back to Experiment Details")
                .href(getViewExperimentDetailsURL(experimentAnnotations.getId(), container)).build()));
        HtmlView view = new HtmlView(DIV(componentList));
        view.setTitle("Data Validation For ProteomeXchange");
        view.setFrame(WebPartView.FrameType.PORTAL);
        return view;
    }

    private static ButtonBuilder getStartDataValidationButton(ExperimentAnnotations expAnnotations, Container container)
    {
        return getStartDataValidationButton("Start Data Validation", expAnnotations, container);
    }

    private static ButtonBuilder getRerunDataValidationButton(ExperimentAnnotations expAnnotations, Container container)
    {
        return getStartDataValidationButton("Rerun Validation", expAnnotations, container);
    }

    private static ButtonBuilder getStartDataValidationButton(String buttonText, ExperimentAnnotations expAnnotations, Container container)
    {
        return getStartDataValidationButton(expAnnotations, container,
                buttonText,
                "Are you sure you want to start data validation?", true);
    }

    private static ButtonBuilder getStartDataValidationButton(ExperimentAnnotations expAnnotations, Container container,
                                                              String buttonText, String confirmMessage, boolean forSubmit)
    {
        var validateDataUrl = getSubmitPxValidationJobUrl(expAnnotations, container);
        if (!forSubmit)
        {
            validateDataUrl.addParameter("forSubmit", false);
        }
        return new ButtonBuilder(buttonText).href(validateDataUrl).usePost(confirmMessage);
    }

    @NotNull
    private static HtmlView getDataValidationIncompleteView(DataValidation dataValidation, boolean forSubmit, ExperimentAnnotations experimentAnnotations, Container container)
    {
        var pipelineJobStatus = DataValidationManager.getPipelineJobStatus(dataValidation);

        if (DataValidationManager.isRunningStatus(pipelineJobStatus))
        {
            if (forSubmit)
            {
                // Validation job is still running; redirect to validation status page
                throw new RedirectException(getPxValidationStatusUrl(experimentAnnotations.getId(),
                        dataValidation.getId(), container));
            }
            else
            {
                return new HtmlView(DIV("Validation job is not complete.", BR(),
                        new ButtonBuilder("View Validation Status")
                                .href(getPxValidationStatusUrlNotForSubmit(dataValidation.getExperimentAnnotationsId(), dataValidation.getId(), container))
                                .build()));
            }
        }
        else
        {
            // The job errored out / was cancelled / deleted
            var jobDetailsUrl = PageFlowUtil.urlProvider(PipelineStatusUrls.class).urlDetails(container, dataValidation.getJobId());
            return getStartValidationView(DIV(
                    "Data validation with Id " + dataValidation.getId() + " is incomplete.",
                    pipelineJobStatus != null ?
                            SPAN("The status of the pipeline job (Id: " + dataValidation.getJobId() + ") is ",
                                LinkBuilder.labkeyLink(pipelineJobStatus.getStatus(), jobDetailsUrl))
                            : " The pipeline job (Id: " + dataValidation.getJobId() + ") may have been deleted."),
                    forSubmit, experimentAnnotations, container, null);
        }
    }

    @NotNull
    private static List<Container> getAllSubfolders(Container parent)
    {
        return ContainerManager.getAllChildren(parent).stream().filter(child -> !child.equals(parent)).collect(Collectors.toList());
    }

    // Returns a list of folders from the given folders where the user does not have read permissions
    @NotNull
    private static List<Container> getHiddenFolders(List<Container> folders, User user)
    {
        return folders.stream().filter(c -> !c.hasPermission(user, ReadPermission.class)).collect(Collectors.toList());
    }

    private static DOM.Renderable getSubfolderListHtml(Container parent, List<Container> children)
    {
        return UL(
            children.stream()
                .filter(child -> !child.equals(parent))
                .map(child -> LI(
                    LinkBuilder.simpleLink(parent.getParsedPath().relativize(child.getParsedPath()).toString(), PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(child))
                ))
        );
    }

    private static ButtonBuilder getExcludeSubfoldersButton(ExperimentAnnotations exptAnnotations)
    {
        return new ButtonBuilder("Exclude Subfolders")
                .href(new ActionURL(ExcludeSubFoldersInExperimentAction.class, exptAnnotations.getContainer()).addParameter("id", exptAnnotations.getId()))
                .usePost();
    }

    private static final int RANDOM_URL_SIZE = 6;
    private static void assignShortCopyUrl(PublishExperimentForm form)
    {
        ShortURLService shortUrlService = ShortURLService.get();
        String baseUrl = form.getShortAccessUrl() + "_";
        while(true)
        {
            String random = RandomStringUtils.randomAlphanumeric(RANDOM_URL_SIZE);
            ShortURLRecord shortURLRecord = shortUrlService.resolveShortURL(baseUrl + random);
            if(shortURLRecord == null)
            {
                form.setShortCopyUrl(baseUrl + random);
                break;
            }
        }
    }

    public static final class PublishExperimentFormBean
    {
        private final PublishExperimentForm _form;
        private final List<Journal> _journalList;
        private final List<DataLicense> _dataLicenseList;
        private final ExperimentAnnotations _experimentAnnotations;
        private final boolean _accessUrlEditable; // flag which determines if the "Permanent Link" field in the form is editable

        public PublishExperimentFormBean(PublishExperimentForm form, List<Journal> journalList, List<DataLicense> dataLicenseList, ExperimentAnnotations experimentAnnotations)
        {
            _form = form;
            _journalList = journalList;
            _dataLicenseList = dataLicenseList;
            _experimentAnnotations = experimentAnnotations;
            JournalSubmission js = SubmissionManager.getJournalSubmission(experimentAnnotations.getId(), form.getJournalId(), experimentAnnotations.getContainer());
            // "Permanent Link" field in the form should not be editable if one or more copies of this experiment already exist in the journal project
            _accessUrlEditable = js == null ? true : js.getCopiedSubmissions().isEmpty();
        }

        public PublishExperimentForm getForm()
        {
            return _form;
        }

        public List<Journal> getJournalList()
        {
            return _journalList;
        }

        public List<DataLicense> getDataLicenseList()
        {
            return _dataLicenseList;
        }

        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public boolean isAccessUrlEditable()
        {
            return _accessUrlEditable;
        }
    }

    public static final class PanoramaPublicRequest
    {
        private PublishExperimentForm _form;
        private ExperimentAnnotations _experimentAnnotations;
        private Journal _journal;

        public PanoramaPublicRequest()
        {
        }

        public PanoramaPublicRequest(ExperimentAnnotations experimentAnnotations, Journal journal, PublishExperimentForm form)
        {
            _form = form;
            _experimentAnnotations = experimentAnnotations;
            _journal = journal;
        }

        public PublishExperimentForm getForm()
        {
            return _form;
        }

        public void setForm(PublishExperimentForm form)
        {
            _form = form;
        }

        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public void setExperimentAnnotations(ExperimentAnnotations experimentAnnotations)
        {
            _experimentAnnotations = experimentAnnotations;
        }

        public Journal getJournal()
        {
            return _journal;
        }

        public void setJournal(Journal journal)
        {
            _journal = journal;
        }

        public String getShortAccessUrl()
        {
            return _form.getShortAccessUrl();
        }

        public String getShortCopyUrl()
        {
            return _form.getShortCopyUrl();
        }

        public boolean isUpdate()
        {
            return _form.isUpdate();
        }

        public boolean isResubmit()
        {
            return _form.isResubmit();
        }

        public boolean isKeepPrivate()
        {
            return _form.isKeepPrivate();
        }

        public boolean isGetPxid()
        {
            return _form.isGetPxid();
        }

        public boolean isIncompletePxSubmission()
        {
            return _form.isIncompletePxSubmission();
        }

        public String getLabHeadName()
        {
            return _form.getLabHeadName();
        }

        public String getLabHeadAffiliation()
        {
            return _form.getLabHeadAffiliation();
        }

        public String getLabHeadEmail()
        {
            return _form.getLabHeadEmail();
        }

        public String getDataLicense()
        {
            return _form.getDataLicense();
        }
    }

    public static class PublishExperimentForm extends ExperimentIdForm
    {
        private int _journalId;
        private String _shortAccessUrl;
        private String _shortCopyUrl;
        private boolean _update;
        private boolean _keepPrivate;
        private boolean _getPxid;
        private boolean _incompletePxSubmission;
        private String _labHeadName;
        private String _labHeadAffiliation;
        private String _labHeadEmail;
        private String _dataLicense;
        private boolean _requestConfirmed;
        private boolean _resubmit;
        private Integer _validationId;

        private boolean _doSubfolderCheck = true;

        public int getJournalId()
        {
            return _journalId;
        }

        public void setJournalId(int journalId)
        {
            _journalId = journalId;
        }

        public String getShortAccessUrl()
        {
            return _shortAccessUrl;
        }

        public void setShortAccessUrl(String shortAccessUrl)
        {
            _shortAccessUrl = shortAccessUrl;
        }

        public String getShortCopyUrl()
        {
            return _shortCopyUrl;
        }

        public void setShortCopyUrl(String shortCopyUrl)
        {
            _shortCopyUrl = shortCopyUrl;
        }

        public Journal lookupJournal()
        {
            return JournalManager.getJournal(getJournalId());
        }

        public boolean isUpdate()
        {
            return _update;
        }

        public void setUpdate(boolean update)
        {
            _update = update;
        }

        public boolean isKeepPrivate()
        {
            return _keepPrivate;
        }

        public void setKeepPrivate(boolean keepPrivate)
        {
            _keepPrivate = keepPrivate;
        }

        public boolean isGetPxid()
        {
            return _getPxid;
        }

        public void setGetPxid(boolean getPxid)
        {
            _getPxid = getPxid;
        }

        public boolean isIncompletePxSubmission()
        {
            return _incompletePxSubmission;
        }

        public void setIncompletePxSubmission(boolean incompletePxSubmission)
        {
            _incompletePxSubmission = incompletePxSubmission;
        }

        public String getLabHeadName()
        {
            return _labHeadName;
        }

        public void setLabHeadName(String labHeadName)
        {
            _labHeadName = labHeadName;
        }

        public String getLabHeadAffiliation()
        {
            return _labHeadAffiliation;
        }

        public void setLabHeadAffiliation(String labHeadAffiliation)
        {
            _labHeadAffiliation = labHeadAffiliation;
        }

        public String getLabHeadEmail()
        {
            return _labHeadEmail;
        }

        public void setLabHeadEmail(String labHeadEmail)
        {
            _labHeadEmail = labHeadEmail;
        }

        public String getDataLicense()
        {
            return _dataLicense;
        }

        public void setDataLicense(String dataLicense)
        {
            _dataLicense = dataLicense;
        }

        public boolean isRequestConfirmed()
        {
            return _requestConfirmed;
        }

        public void setRequestConfirmed(boolean requestConfirmed)
        {
            _requestConfirmed = requestConfirmed;
        }

        public boolean isResubmit()
        {
            return _resubmit;
        }

        public void setResubmit(boolean resubmit)
        {
            _resubmit = resubmit;
        }

        public Integer getValidationId()
        {
            return _validationId;
        }

        public void setValidationId(Integer validationId)
        {
            _validationId = validationId;
        }

        public boolean isDoSubfolderCheck()
        {
            return _doSubfolderCheck;
        }

        public void setDoSubfolderCheck(boolean doSubfolderCheck)
        {
            _doSubfolderCheck = doSubfolderCheck;
        }

        public boolean skipPxCheck()
        {
            return !_getPxid;
        }
    }
    // ------------------------------------------------------------------------
    // END Action for publishing an experiment (provide copy access to a journal)
    // ------------------------------------------------------------------------

    public static ExperimentAnnotations getValidExperiment(ExperimentIdForm form, Container container, ViewContext viewContext, Errors errors)
    {
        ExperimentAnnotations experimentAnnotations = form.lookupExperiment();
        if (experimentAnnotations == null)
        {
            errors.reject(ERROR_MSG, "No experiment found for Id " + form.getId());
            return null;
        }

        ensureCorrectContainer(container, experimentAnnotations.getContainer(), viewContext);

        return experimentAnnotations;
    }

    public static class MissingMetadataBean
    {
        private final ExperimentAnnotations _expAnnotations;
        private final MissingMetadata _missingMetadata;
        private final boolean _pxSubmission;
        private final boolean _forSubmit;

        public MissingMetadataBean(ExperimentAnnotations expAnnotations, boolean pxSubmission, MissingMetadata missingMetadata, boolean forSubmit)
        {
            _expAnnotations = expAnnotations;
            _pxSubmission = pxSubmission;
            _missingMetadata = missingMetadata;
            _forSubmit = forSubmit;
        }

        public MissingMetadataBean(ExperimentAnnotations expAnnotations, boolean pxSubmission, MissingMetadata missingMetadata)
        {
            this(expAnnotations, pxSubmission, missingMetadata, true);
        }

        public ExperimentAnnotations getExpAnnotations()
        {
            return _expAnnotations;
        }

        public MissingMetadata getMissingMetadata()
        {
            return _missingMetadata;
        }

        public boolean isPxSubmission()
        {
            return _pxSubmission;
        }
    }

    @RequiresPermission(AdminPermission.class)
    public static class SubmitPxValidationJobAction extends FormHandlerAction<PxDataValidationForm>
    {
        private int _validationId;
        @Override
        public boolean handlePost(PxDataValidationForm form, BindException errors)
        {
            ExperimentAnnotations experimentAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);

            if (experimentAnnotations != null)
            {
                DataValidation validation = submitValidationJob(experimentAnnotations, getUser(), getViewContext(), errors);
                if (validation != null)
                {
                    _validationId = validation.getId();
                    return true;
                }
            }
            return false;
        }

        private DataValidation submitValidationJob(@NotNull ExperimentAnnotations experimentAnnotations, @NotNull User user,
                                                          @NotNull ViewContext viewContext, BindException errors)
        {
            try{
                Container container = experimentAnnotations.getContainer();
                PipeRoot root = PipelineService.get().findPipelineRoot(container);
                if (root == null || !root.isValid())
                {
                    throw new NotFoundException("No valid pipeline root found for " + container.getPath());
                }
                ViewBackgroundInfo info = new ViewBackgroundInfo(container, user, viewContext.getActionURL());

                DataValidation validation = new DataValidation(experimentAnnotations.getId());
                try (DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
                {
                    validation = DataValidationManager.saveDataValidation(validation, user);
                    PxDataValidationPipelineJob job = new PxDataValidationPipelineJob(info, root, experimentAnnotations, validation.getId());
                    PipelineService.get().queueJob(job);
                    Long jobId = PipelineService.get().getJobId(user, container, job.getJobGUID());
                    if (jobId == null)
                    {
                        errors.reject(ERROR_MSG, "Data validation job was not submitted for experiment Id: " + experimentAnnotations.getId());
                        return null;
                    }
                    else
                    {
                        validation.setJobId(jobId);
                        validation = DataValidationManager.updateDataValidation(validation, user);
                    }

                    transaction.commit();
                    return validation;
                }
            }
            catch (PipelineValidationException e)
            {
                errors.reject(ERROR_MSG, "There was an error starting a pipeline job to validate the data for ProteomeXchange.");
            }
            return null;
        }

        @Override
        public URLHelper getSuccessURL(PxDataValidationForm form)
        {
            return form.isForSubmit() ? getPxValidationStatusUrl(form.getId(), _validationId, getContainer())
                    : getPxValidationStatusUrlNotForSubmit(form.getId(), _validationId, getContainer());
        }

        @Override
        public void validateCommand(PxDataValidationForm form, Errors errors)
        {
            var validationJobs = PipelineService.get().getActivePipelineJobs(getUser(), getContainer(), PxValidationPipelineProvider.NAME);
            if (!validationJobs.isEmpty())
            {
                var job = validationJobs.size() > 1 ? "jobs" : "job";
                errors.reject(ERROR_MSG, String.format("%d data validation %s %s already running in this folder. Wait for the running %s to finish, or cancel the %s and try again.",
                        validationJobs.size(), job, validationJobs.size() > 1 ? "are" : "is", job, job));
            }
        }
    }


    @RequiresPermission(AdminPermission.class)
    public static class PxValidationStatusAction extends SimpleViewAction<PxDataValidationForm>
    {
        ExperimentAnnotations _experimentAnnotations;
        @Override
        public ModelAndView getView(PxDataValidationForm form, BindException errors)
        {
            _experimentAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (_experimentAnnotations == null)
            {
                return new SimpleErrorView(errors);
            }

            var validation = DataValidationManager.getValidation(form.getValidationId(), getContainer());
            if (validation == null)
            {
                errors.reject(ERROR_MSG,
                        String.format("Could not find a data validation row with Id %d, in the folder '%s'.", form.getValidationId(), getContainer().getPath()));
                return new SimpleErrorView(errors);
            }

            if (validation.getExperimentAnnotationsId() != _experimentAnnotations.getId())
            {
                errors.reject(ERROR_MSG, "Validation Id in the form does not belong to experiment Id " + _experimentAnnotations.getId());
                return new SimpleErrorView(errors, false);
            }

            long jobId = validation.getJobId();
            PipelineStatusFile pipelineJobStatus = PipelineService.get().getStatusFile(jobId);
            JournalSubmission js = SubmissionManager.getNewestJournalSubmission(_experimentAnnotations);
            JspView view;
            if (validation.isComplete())
            {
                Status validationStatus = DataValidationManager.getStatus(validation, getUser());

                view = new JspView<>("/org/labkey/panoramapublic/view/publish/pxValidationStatus.jsp",
                        new PxValidationStatusBean(_experimentAnnotations, js, pipelineJobStatus, validationStatus));
            }
            else
            {
                view = new JspView<>("/org/labkey/panoramapublic/view/publish/pxValidationRunning.jsp",
                        new PxValidationStatusBean(_experimentAnnotations, validation, js, pipelineJobStatus));
            }
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Data Validation Result");
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Data Validation");
        }
    }

    public static class PxValidationStatusBean
    {
        private final ExperimentAnnotations _expAnnotations;
        private final DataValidation _dataValidation;
        private final JournalSubmission _journalSubmission;
        private final PipelineStatusFile _pipelineJobStatus;
        private Status _pxValidationStatus;

        public PxValidationStatusBean(@NotNull ExperimentAnnotations expAnnotations, @NotNull DataValidation dataValidation,
                                      @Nullable JournalSubmission journalSubmission, @Nullable PipelineStatusFile pipelineJobStatus)
        {
            _expAnnotations = expAnnotations;
            _dataValidation = dataValidation;
            _journalSubmission = journalSubmission;
            _pipelineJobStatus = pipelineJobStatus;
        }

        public PxValidationStatusBean(@NotNull ExperimentAnnotations expAnnotations, @Nullable JournalSubmission journalSubmission,
                                      @Nullable PipelineStatusFile pipelineJobStatus, @NotNull Status validationStatus)
        {
            this(expAnnotations, validationStatus.getValidation(), journalSubmission, pipelineJobStatus);
            _pxValidationStatus = validationStatus;
        }

        public @NotNull ExperimentAnnotations getExpAnnotations()
        {
            return _expAnnotations;
        }

        public @NotNull DataValidation getDataValidation()
        {
            return _dataValidation;
        }

        public @Nullable JournalSubmission getJournalSubmission()
        {
            return _journalSubmission;
        }

        public @Nullable Submission getSubmission()
        {
            return _journalSubmission != null ? _journalSubmission.getLatestSubmission() : null;
        }

        public @Nullable Integer getJournalId()
        {
            return _journalSubmission != null ? _journalSubmission.getJournalId() : null;
        }

        public @Nullable PipelineStatusFile getPipelineJobStatus()
        {
            return _pipelineJobStatus;
        }

        public @Nullable Status getPxValidationStatus()
        {
            return _pxValidationStatus;
        }
    }

    @RequiresPermission(AdminPermission.class)
    public static class PxValidationStatusApiAction extends ReadOnlyApiAction<PxDataValidationForm>
    {
        @Override
        public Object execute(PxDataValidationForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            DataValidation validation = DataValidationManager.getValidation(form.getValidationId(), getContainer());
            if (validation != null)
            {
                long jobId = validation.getJobId();
                PipelineStatusFile status = PipelineService.get().getStatusFile(jobId);
                if (status != null)
                {
                    response.put("jobStatus", status.getStatus());
                }

                Status validationStatus = DataValidationManager.getStatus(form.getValidationId(), getContainer(), getUser());
                if (validationStatus != null)
                {
                    if (!validationStatus.getValidation().isComplete())
                    {
                        response.put("validationProgress", validationStatus.toProgressSummaryJSON());
                    }
                    else
                    {
                        response.put("validationStatus", validationStatus.getPxStatus().getLabel());
                    }
                }
            }
            else
            {
                response.put("error", String.format("Data validation for Id:%d was not found in the folder '%s'.", form.getValidationId(), getContainer().getPath()));
            }
            return response;
        }
    }

    public static class PxDataValidationForm extends ExperimentIdForm
    {
        private int _validationId;
        private boolean _forSubmit = true;

        public int getValidationId()
        {
            return _validationId;
        }

        public void setValidationId(int validationId)
        {
            _validationId = validationId;
        }

        public boolean isForSubmit()
        {
            return _forSubmit;
        }

        public void setForSubmit(boolean forSubmit)
        {
            _forSubmit = forSubmit;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ViewPxValidationsAction extends SimpleViewAction<ExperimentIdForm>
    {
        ExperimentAnnotations _experimentAnnotations;
        @Override
        public ModelAndView getView(ExperimentIdForm form, BindException errors)
        {
            _experimentAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (_experimentAnnotations == null)
            {
                return new SimpleErrorView(errors);
            }

            var view = new VBox();
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Data Validation Results");

            if (DataValidationManager.getValidationJobCount(_experimentAnnotations.getId()) == 0)
            {
                boolean hasProteomicData = ExperimentAnnotationsManager.hasProteomicData(_experimentAnnotations, getUser());
                if (hasProteomicData)
                {
                    view.addView(new HtmlView(DIV(
                            DIV("Data for the experiment has not been validated for a ProteomeXchange submission."),
                            getStartDataValidationButton(_experimentAnnotations, getContainer())
                            )));
                }
                else
                {
                    view.addView(new HtmlView(DIV("This experiment does not contain proteomic data.  Data validation for ProteomeXchange is not required.")));
                }
            }
            else
            {
                var latestValidation = DataValidationManager.getLatestValidation(_experimentAnnotations.getId(), getContainer());
                if (latestValidation != null)
                {
                    HtmlView details = getValidationSummary(DataValidationManager.getStatus(latestValidation, getUser()), _experimentAnnotations, true, getContainer(), getUser());
                    view.addView(details);
                }
                else
                {
                    view.addView(new HtmlView(DIV(errorClass(), "Could not find the latest data validation job")));
                }
                view.addView(new HtmlView(DIV(at(style, "margin:10px;"),
                        getRerunDataValidationButton(_experimentAnnotations, getContainer())
                       )));

                var qSettings = new QuerySettings(getViewContext(), "DataValidation", "DataValidation");
                Sort sort = new Sort();
                sort.appendSortColumn(FieldKey.fromParts("Id"), Sort.SortDirection.DESC, false);
                qSettings.setBaseSort(sort);
                view.addView(new PanoramaPublicSchema(getUser(), getContainer()).createView(getViewContext(), qSettings, errors));
            }

            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Data Validation For ProteomeXchange");
        }
    }

    @NotNull
    private static HtmlView getValidationSummary(Status status, ExperimentAnnotations exptAnnotations, boolean displayExperimentTitle, Container container, User user)
    {
        DataValidation validation = status.getValidation();

        var statusFile = PipelineService.get().getStatusFile(validation.getJobId());
        User createdByUser = UserManager.getUser(validation.getCreatedBy());
        ActionURL validationDetailsUrl = getPxValidationStatusUrl(exptAnnotations.getId(), validation.getId(), container);
        return new HtmlView(TABLE(cl("lk-fields-table"),
                displayExperimentTitle ? row("Experiment: ", DIV(exptAnnotations.getTitle(), HtmlString.NBSP, LinkBuilder.labkeyLink("View Details", getViewExperimentDetailsURL(exptAnnotations.getId(), container)).build())) : HtmlString.EMPTY_STRING,
                row("Last Validation Date: ", validation.getFormattedDate()),
                createdByUser != null ?
                        row("Created By: ", LinkBuilder.simpleLink(createdByUser.getDisplayName(user), PageFlowUtil.urlProvider(UserUrls.class).getUserDetailsURL(container, createdByUser.getUserId(), null))) :
                        row("Created By: ", "Unknown User " + validation.getCreatedBy()),
                row("ProteomeXchange Status:", SPAN(getValidationStatusForSummary(validation, statusFile, exptAnnotations, user),
                        HtmlString.NBSP, LinkBuilder.labkeyLink("[Details]", validationDetailsUrl))),
                row("Validation Log:", statusFile != null ?
                        LinkBuilder.labkeyLink("View log", PageFlowUtil.urlProvider(PipelineStatusUrls.class)
                                .urlDetails(container, validation.getJobId()))
                        : SPAN("Log file not found for job Id " + validation.getJobId()))
        ));
    }

    @NotNull
    private static DOM.Renderable getValidationStatusForSummary(DataValidation validation, PipelineStatusFile pipelineStatus, ExperimentAnnotations exptAnnotations, User user)
    {
        if (validation.isComplete())
        {
            if(DataValidationManager.isValidationOutdated(validation, exptAnnotations, user))
            {
                return warningStatus("The latest validation results are outdated. Please click the button below to re-run validation.");
            }
            else
            {
                var color = PxStatus.Complete == validation.getStatus() ? "darkgreen" : PxStatus.IncompleteMetadata == validation.getStatus() ? "#ef771a" : "#d70101";
                return SPAN(at(style, "color:" + color), B(validation.getStatus().getLabel()));
            }
        }
        else if (pipelineStatus != null)
        {
            if (DataValidationManager.isRunningStatus(pipelineStatus))
            {
                return SPAN(cl("alert-info").at(style, "padding:8px;font-weight:bold;"), "VALIDATION IS RUNNING");
            }
            else if (PipelineJob.TaskStatus.error.matches(pipelineStatus.getStatus()))
            {
                return warningStatus("VALIDATION ERROR");
            }
        }
        return warningStatus("VALIDATION IS INCOMPLETE");
    }

    @NotNull
    private static DOM.Renderable warningStatus(String statusString)
    {
        return SPAN(cl("alert-warning labkey-error").at(style, "padding:8px;font-weight:bold;"), statusString);
    }

    @NotNull
    private static DOM.Renderable row(String title, String value)
    {
        return TR(TD(cl("labkey-form-label"),title), TD(value));
    }

    @NotNull
    private static DOM.Renderable row(String title, DOM.Renderable value)
    {
        return TR(TD(cl("labkey-form-label"),title), TD(value));
    }


    // ------------------------------------------------------------------------
    // BEGIN Action for updating a row in the Submission and JournalExperiment tables
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminPermission.class)
    public static class UpdateSubmissionAction extends AbstractResubmitAction
    {
        private Submission _submission;

        @Override
        Submission getSubmission()
        {
            return _submission;
        }

        @Override
        boolean foundValidSubmissionRequest(PublishExperimentForm form, Errors errors)
        {
            return super.foundValidSubmissionRequest(form, errors) && foundPendingSubmission(errors);
        }

        private boolean foundPendingSubmission(Errors errors)
        {
            // Get the latest submission request that hasn't yet been copied.
            _submission = _journalSubmission.getPendingSubmission();
            if (_submission == null)
            {
                errors.reject(ERROR_MSG, "Could not find a pending submission request for experiment Id " + _experimentAnnotations.getId());
                return false;

            }
            return true;
        }

        @Override
        public ModelAndView getView(PublishExperimentForm form, boolean reshow, BindException errors)
        {
            form.setUpdate(true);
            return super.getView(form, reshow, errors);
        }

        @Override
        void populateForm(PublishExperimentForm form, ExperimentAnnotations exptAnnotations)
        {
            super.populateForm(form, exptAnnotations);
            form.setUpdate(true);
        }

        @Override
        String getFormViewTitle(String journalName)
        {
            return "Update Submission Request to " + journalName;
        }

        @Override
        String getConfirmViewTitle()
        {
            return "Update submission request to " + _journal.getName();
        }

        @Override
        String getSuccessViewTitle()
        {
            return "Updated submission request to " + _journal.getName();
        }

        @Override
        String getSuccessViewText()
        {
            return "Your submission request to " + _journal.getName() + " has been updated.";
        }

        @Override
        boolean doUpdates(PublishExperimentForm form, BindException errors) throws ValidationException
        {
            JournalExperiment journalExperiment = _journalSubmission.getJournalExperiment();
            journalExperiment.setJournalId(form.getJournalId());
            setValuesInSubmission(form, _submission);

            try(DbScope.Transaction transaction = CoreSchema.getInstance().getSchema().getScope().ensureTransaction())
            {
                if(!journalExperiment.getShortAccessUrl().getShortURL().equalsIgnoreCase(form.getShortAccessUrl()))
                {
                    // Change the short copy URL to match the access URL.
                    assignShortCopyUrl(form);
                    SubmissionManager.updateShortUrls(_experimentAnnotations, _journal, journalExperiment, form.getShortAccessUrl(), form.getShortCopyUrl(), getUser());
                }
                SubmissionManager.updateJournalExperiment(journalExperiment, getUser());
                SubmissionManager.updateSubmission(_submission, getUser());

                // Create notifications
                ExperimentAnnotations journalCopy = ExperimentAnnotationsManager.get(_journalSubmission.getLatestCopiedExperimentId());
                PanoramaPublicNotification.notifyUpdated(_experimentAnnotations, _journal, journalExperiment, _submission, journalCopy, getUser());

                transaction.commit();
            }
            return true;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Update Submission Request");
        }
    }
    // ------------------------------------------------------------------------
    // END Action for updating a row in the Submission and JournalExperiment tables
    // ------------------------------------------------------------------------

    @RequiresPermission(AdminPermission.class)
    public abstract static class AbstractResubmitAction extends PublishExperimentAction
    {
        protected JournalSubmission _journalSubmission;

        abstract Submission getSubmission();

        @Override
        boolean validateGetRequest(PublishExperimentForm form, BindException errors)
        {
            return super.validateGetRequest(form, errors) && foundValidSubmissionRequest(form, errors);
        }

        boolean foundValidSubmissionRequest(PublishExperimentForm form, Errors errors)
        {
            _journal = JournalManager.getJournal(form.getJournalId());
            if (_journal == null)
            {
                errors.reject(ERROR_MSG,"Could not find a journal for Id " + form.getJournalId());
                return false;
            }
            _journalSubmission = SubmissionManager.getJournalSubmission(_experimentAnnotations.getId(), _journal.getId(), getContainer());
            if (_journalSubmission == null)
            {
                errors.reject(ERROR_MSG,"Could not find a submission request for experiment Id " + _experimentAnnotations.getId()
                        + " to the journal '" + _journal.getName() + "' in the folder '" + getContainer().getPath() + "'");
                return false;
            }
            return true;
        }

        @Override
        protected void checkForValidation(ExperimentAnnotations experimentAnnotations, PublishExperimentForm form)
        {
            if (form.getValidationId() == null)
            {
                var validation = DataValidationManager.getLatestValidation(experimentAnnotations.getId(), experimentAnnotations.getContainer());
                if (validation != null)
                {
                    if ((validation.isComplete() && !DataValidationManager.isValidationOutdated(validation, experimentAnnotations, getUser()))
                            || DataValidationManager.isPipelineJobRunning(validation))
                    {
                        // Redirect to validation status page
                        throw new RedirectException(getPxValidationStatusUrl(_experimentAnnotations.getId(),
                                validation.getId(), _experimentAnnotations.getContainer()));
                    }
                    form.setValidationId(validation.getId());
                }
            }
        }

        void populateForm(PublishExperimentForm form, ExperimentAnnotations exptAnnotations)
        {
            form.setShortAccessUrl(_journalSubmission.getShortAccessUrl().getShortURL());
            form.setJournalId(_journalSubmission.getJournalId());
            Submission submission = getSubmission();
            form.setKeepPrivate(submission.isKeepPrivate());
            // Do not use the lab head information provided in the previous submission request if the ExperimentAnnotations
            // is now associated with a LabKey user as the lab head.
            if (exptAnnotations.getLabHeadUser() == null)
            {
                form.setLabHeadName(submission.getLabHeadName());
                form.setLabHeadEmail(submission.getLabHeadEmail());
                form.setLabHeadAffiliation(submission.getLabHeadAffiliation());
            }
            DataLicense license = submission.getDataLicense();
            form.setDataLicense(license == null ? DataLicense.defaultLicense().name() : license.name());
            if (_dataValidation != null)
            {
                form.setIncompletePxSubmission(_dataValidation.getStatus().incompleteSubmission());
            }
        }

        void setValuesInSubmission(PublishExperimentForm form, Submission submission)
        {
            submission.setKeepPrivate(form.isKeepPrivate());
            submission.setPxidRequested(form.isGetPxid());
            submission.setIncompletePxSubmission(form.isIncompletePxSubmission());
            submission.setDataLicense(DataLicense.resolveLicense(form.getDataLicense()));
            submission.setLabHeadName(form.getLabHeadName());
            submission.setLabHeadEmail(form.getLabHeadEmail());
            submission.setLabHeadAffiliation(form.getLabHeadAffiliation());
        }

        @Override
        void validateJournal(Errors errors, ExperimentAnnotations experiment, Journal journal)
        {
            Journal oldJournal = JournalManager.getJournal(_journalSubmission.getJournalId());
            if(oldJournal != null && (oldJournal.getId() != journal.getId()))
            {
                super.validateJournal(errors, experiment, journal);
            }
        }

        @Override
        void validateShortAccessUrl(PublishExperimentForm form, Errors errors)
        {
            ShortURLRecord accessUrlRecord = _journalSubmission.getShortAccessUrl();
            if(!accessUrlRecord.getShortURL().equals(form.getShortAccessUrl()))
            {
                super.validateShortAccessUrl(form, errors);
            }
        }

        @Override
        void validateForm(PublishExperimentForm form, Errors errors)
        {
            if (foundValidSubmissionRequest(form, errors))
            {
                super.validateForm(form, errors);
            }
        }
    }

    // ------------------------------------------------------------------------
    // BEGIN Action for deleting a row in the panoramapublic.Submission table.
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminPermission.class)
    public static class DeleteSubmissionAction extends ConfirmAction<IdForm>
    {
        private ExperimentAnnotations _experimentAnnotations;
        private Journal _journal;
        private JournalSubmission _journalSubmission;
        private Submission _submission;

        @Override
        public void validateCommand(IdForm form, Errors errors)
        {
            _submission = SubmissionManager.getSubmission(form.getId(), getContainer());
            if (_submission == null)
            {
                errors.reject(ERROR_MSG, "Could not find a submission for Id: " + form.getId() + " in the folder '" + getContainer().getPath() + "'");
                return;
            }
            if (_submission.hasCopy())
            {
                errors.reject(ERROR_MSG, "This submission request has already been copied. It cannot be deleted.");
                return;
            }

            _journalSubmission = SubmissionManager.getJournalSubmission(_submission.getJournalExperimentId(), getContainer());
            if (_journalSubmission == null)
            {
                errors.reject(ERROR_MSG,"Could not find a JournalExperiment with Id: " + _submission.getJournalExperimentId() + " in the folder '" + getContainer().getPath() + "'");
                return;
            }

            _experimentAnnotations = ExperimentAnnotationsManager.get(_journalSubmission.getExperimentAnnotationsId());
            if (_experimentAnnotations == null)
            {
                errors.reject(ERROR_MSG,"Could not find an experiment with Id: " + _journalSubmission.getExperimentAnnotationsId());
                return;
            }

            ensureCorrectContainer(getContainer(), _experimentAnnotations.getContainer(), getViewContext());

            _journal = JournalManager.getJournal(_journalSubmission.getJournalId());
            if (_journal == null)
            {
                errors.reject(ERROR_MSG, "Could not find a journal with Id: " + _journalSubmission.getJournalId());
            }
        }

        @Override
        public ModelAndView getConfirmView(IdForm form, BindException errors)
        {
            setTitle("Confirm Delete Submission");
            HtmlView view = new HtmlView(DIV("Are you sure you want to cancel your submission request to " + _journal.getName() + "?",
                    BR(), BR(),
                    SPAN("Experiment: " + _experimentAnnotations.getTitle())));
            view.setTitle("Cancel Submission Request to " + _journal.getName());
            return view;
        }

        @Override
        public boolean handlePost(IdForm form, BindException errors)
        {
            try(DbScope.Transaction transaction = PanoramaPublicSchema.getSchema().getScope().ensureTransaction())
            {
                SubmissionManager.deleteSubmission(_submission, getUser());
                JournalManager.removeJournalPermissions(_experimentAnnotations, _journal, getUser());

                // Create notifications
                PanoramaPublicNotification.notifyDeleted(_experimentAnnotations, _journal, _journalSubmission.getJournalExperiment(), getUser());

                transaction.commit();
            }

            return true;
        }

        @Override
        public String getConfirmText()
        {
            return "Yes";
        }

        @Override
        public String getCancelText()
        {
            return "No";
        }

        @NotNull
        @Override
        public URLHelper getSuccessURL(IdForm form)
        {
            return PanoramaPublicController.getViewExperimentDetailsURL(_experimentAnnotations.getId(), getContainer());
        }
    }

    // ------------------------------------------------------------------------
    // END Action for deleting a row in the panoramapublic.Submission table.
    // ------------------------------------------------------------------------

    // ------------------------------------------------------------------------
    // BEGIN Action for resubmitting an experiment
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminPermission.class)
    public static class ResubmitExperimentAction extends AbstractResubmitAction
    {
        private Submission _lastCopiedSubmission;

        @Override
        Submission getSubmission()
        {
            return _lastCopiedSubmission;
        }

        @Override
        boolean foundValidSubmissionRequest(PublishExperimentForm form, Errors errors)
        {
            return super.foundValidSubmissionRequest(form, errors) && foundLastCopiedSubmission(errors) && canResubmit(form, errors);
        }

        private boolean foundLastCopiedSubmission(Errors errors)
        {
            if (_journalSubmission.hasPendingSubmission())
            {
                errors.reject(ERROR_MSG,"This experiment is already submitted and is pending copy. It cannot be resubmitted.");
                return false;
            }

            _lastCopiedSubmission = _journalSubmission.getLatestCopiedSubmission();
            if (_lastCopiedSubmission == null)
            {
                errors.reject(ERROR_MSG,"Could not find the last copied submission for experiment Id " + _experimentAnnotations.getId());
                return false;
            }
            return true;
        }

        @Override
        public ModelAndView getView(PublishExperimentForm form, boolean reshow, BindException errors)
        {
            form.setResubmit(true);
            return super.getView(form, reshow, errors);
        }

        private boolean canResubmit(PublishExperimentForm form, Errors errors)
        {
            ExperimentAnnotations journalCopy = ExperimentAnnotationsManager.get(_lastCopiedSubmission.getCopiedExperimentId());
            if(journalCopy == null)
            {
                errors.reject(ERROR_MSG,"This experiment does not have an existing copy on " + _journal.getName() + ".  It cannot be resubmitted.");
                return false;
            }
            if (journalCopy.getPxid() != null && !form.isGetPxid())
            {
                errors.reject(ERROR_MSG,"The existing copy on " + _journal.getName() + " was assigned a ProteomeXchange Id." +
                        " The experiment cannot be resubmitted without a ProteomeXchange Id.");
                return false;
            }
            if(journalCopy.isFinal())
            {
                Journal journal = JournalManager.getJournal(_journalSubmission.getJournalId());
                errors.reject(ERROR_MSG,"The experiment cannot be resubmitted. It has been copied to " + journal.getName()
                        + ", and the copy is final. The publication link is " + PageFlowUtil.filter(journalCopy.getPublicationLink()));
                return false;
            }
            return true;
        }

        @Override
        void populateForm(PublishExperimentForm form, ExperimentAnnotations exptAnnotations)
        {
            super.populateForm(form, exptAnnotations);
            form.setResubmit(true);
        }

        @Override
        String getFormViewTitle(String journalName)
        {
            return "Resubmit Request to " + journalName;
        }

        @Override
        public ModelAndView getConfirmView(PublishExperimentForm form, BindException errors)
        {
            setTitle("Confirm Resubmit Experiment");
            return super.getConfirmView(form, errors);
        }

        @Override
        protected String getConfirmViewTitle()
        {
            return "Confirm resubmission request to " + _journal.getName();
        }

        @Override
        String getSuccessViewTitle()
        {
            return "Request resubmitted to " + _journal.getName();
        }

        @Override
        String getSuccessViewText()
        {
            return "Your request to " + _journal.getName() + " has been resubmitted.";
        }

        @Override
        boolean doUpdates(PublishExperimentForm form, BindException errors)
        {
            try (DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
            {
                Submission submission = createNewSubmission(_journalSubmission.getJournalExperiment(), form);

                // Give the journal permission to copy the folder
                Group journalGroup = org.labkey.api.security.SecurityManager.getGroup(_journal.getLabkeyGroupId());
                JournalManager.addJournalPermissions(_experimentAnnotations, journalGroup, getUser());

                ExperimentAnnotations copiedExpt = ExperimentAnnotationsManager.get(_lastCopiedSubmission.getCopiedExperimentId());
                PanoramaPublicNotification.notifyResubmitted(_experimentAnnotations, _journal, _journalSubmission.getJournalExperiment(), submission, copiedExpt, getUser());

                transaction.commit();
            }

            return true;
        }

        private Submission createNewSubmission(JournalExperiment journalExperiment, PublishExperimentForm form)
        {
            Submission submission = new Submission();
            submission.setJournalExperimentId(journalExperiment.getId());
            setValuesInSubmission(form, submission);
            return SubmissionManager.saveSubmission(submission, getUser());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Resubmit Request");
        }
    }

    // ------------------------------------------------------------------------
    // END Action for resubmitting an experiment
    // ------------------------------------------------------------------------

    @RequiresPermission(ReadPermission.class)
    public static class CompleteInstrumentAction extends ReadOnlyApiAction<CompletionFieldForm>
    {
        @Override
        public ApiResponse execute(CompletionFieldForm completionForm, BindException errors)
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            List<JSONObject> completions = new ArrayList<>();

            List<PsiInstrumentParser.PsiInstrument> instruments = new ArrayList<>();
            try
            {
                instruments = PsiInstrumentParser.getInstruments();
            }
            catch (PxException e)
            {
                errors.addError(new LabKeyError("Error reading instrument names from file. " + e.getMessage()));
                LOG.error("Error reading instrument names from file.", e);
            }
            for (PsiInstrumentParser.PsiInstrument instrument : instruments)
            {
                completions.add(new AjaxCompletion(instrument.getDisplayName(), instrument.getName()).toJSON());
            }

            response.put("completions", completions);

            return response;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class CompleteOrganismAction extends ReadOnlyApiAction<CompletionFieldForm>
    {
        @Override
        public ApiResponse execute(CompletionFieldForm completionForm, BindException errors)
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            List<JSONObject> completions = new ArrayList<>();

            try
            {
                if(!StringUtils.isBlank(completionForm.getToken()))
                {
                    completions = NcbiUtils.getCompletions(completionForm.getToken());
                    LOG.info("found {} matches from NCBI for query string {}", completions.size(), PageFlowUtil.encodeURIComponent(completionForm.getToken()));
                }
            }
            catch(Exception e)
            {
                errors.addError(new LabKeyError("Error getting organisms from NCBI. " + e.getMessage()));
                LOG.error("Error getting organisms from NCBI .", e);
            }

            response.put("completions", completions);
            return response;
        }
    }

    public static class CompletionFieldForm
    {
        private String _token;

        public String getToken()
        {
            return _token == null ? "" : _token;
        }

        public void setToken(String substring)
        {
            _token = substring;
        }
    }


    @RequiresPermission(AdminPermission.class)
    public static class DataValidationCheckAction extends PublishExperimentAction
    {
        @Override
        public ModelAndView getView(PublishExperimentForm form, boolean reshow, BindException errors)
        {
            form.setDoSubfolderCheck(false);
            form.setGetPxid(true);
            return super.getView(form, reshow, errors);
        }

        @Override
        protected void checkIfResubmit(ExperimentAnnotations experimentAnnotations, PublishExperimentForm form, Errors errors)
        {
            // For this action we don't need to check if this is a 'resubmit'
        }

        @Override
        protected @NotNull ModelAndView getMissingMetadataView(ExperimentAnnotations expAnnotations, MissingMetadata missingMedata, boolean pxSubmission, BindException errors)
        {
            return getMissingMetadataView(new MissingMetadataBean(expAnnotations, pxSubmission, missingMedata, false), "Missing Metadata in Experiment", errors);
        }

        @Override
        protected @NotNull HtmlView getStartValidationView()
        {
            return getStartValidationView(null, false);
        }

        @Override
        protected @NotNull HtmlView getStartValidationView(DOM.Renderable message)
        {
            return getStartValidationView(message, false);
        }

        @Override
        protected WebPartView getPublishFormView(PublishExperimentForm form, ExperimentAnnotations exptAnnotations, BindException errors)
        {
            // This action does not submit the form. This view will be displayed if the data is
            // 1. Small molecule data (not submitted to PX)
            // 2. OR The data is valid for a ProteomeXchange submission (either "complete" or "...missing data and/or metadata")
            if (ExperimentAnnotationsManager.hasProteomicData(_experimentAnnotations, getUser()))
            {
                return new HtmlView(DIV("Data is valid for a ProteomeXchange submission.",
                        BR(),
                        new ButtonBuilder("View Validation Details")
                                .href(getPxValidationStatusUrlNotForSubmit(_experimentAnnotations.getId(), _dataValidation.getId(), getContainer()))
                                .build())
                );
            }
            else
            {
                return new HtmlView(DIV("This experiment does not have any proteomic data. Data validation for a ProteomeXchange submission is not required."));
            }
        }

        @Override
        public void validateCommand(PublishExperimentForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(PublishExperimentForm form, BindException errors) throws Exception
        {
            errors.reject(ERROR_MSG, "Post method is not allowed for " + getActionName(DataValidationCheckAction.class));
            return false;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Data Validation Check");
        }
    }

    private static boolean hasSkylineDocs(@NotNull ExperimentAnnotations expAnnot)
    {
        TargetedMSService service = TargetedMSService.get();
        if(service != null)
        {
            Set<Container> expContainers = expAnnot.isIncludeSubfolders() ? ContainerManager.getAllChildren(expAnnot.getContainer())
                    : Collections.singleton(expAnnot.getContainer());
            return expContainers.stream().anyMatch(container -> !service.getRuns(container).isEmpty());
        }
        return false;
    }

    // ------------------------------------------------------------------------
    // BEGIN Actions for ProteomeXchange
    // ------------------------------------------------------------------------
    public enum PX_METHOD {GET_ID, VALIDATE, SUBMIT, UPDATE}

    @RequiresPermission(AdminOperationsPermission.class)
    public static class GetPxActionsAction extends FormViewAction<PxActionsForm>
    {
        private ExperimentAnnotations _expAnnot;
        private JournalExperiment _journalExperiment;
        private Submission _submission;
        private Status _validationStatus;
        private String _pxResponse;

        @Override
        public void validateCommand(PxActionsForm form, Errors errors)
        {
            _expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if(_expAnnot == null)
            {
               return;
            }

            if(!_expAnnot.isJournalCopy())
            {
                errors.reject(ERROR_MSG, "ProteomeXchange actions can only be executed on a Panorama Public copy.");
                return;
            }

            JournalSubmission journalSubmission = SubmissionManager.getSubmissionForJournalCopy(_expAnnot);
            if (journalSubmission == null)
            {
                errors.reject(ERROR_MSG, "Cannot find the submission request for copied experiment ID: " + _expAnnot.getId());
                return;
            }
            _journalExperiment = journalSubmission.getJournalExperiment();
            _submission = journalSubmission.getSubmissionForCopiedExperiment(_expAnnot.getId());
            if (_submission == null)
            {
                errors.reject(ERROR_MSG, "Cannot find a row in the submission table for copied experiment ID: " + _expAnnot.getId());
                return;
            }

            var validation = DataValidationManager.getLatestValidation(_expAnnot.getId(), getContainer());
            if (validation == null)
            {
                errors.reject(ERROR_MSG, "Data Validation for a ProteomeXchange submission was not found for experiment Id " + _expAnnot.getId());
                return;
            }
            if (!validation.isComplete())
            {
                errors.reject(ERROR_MSG, "Data Validation Id " + _expAnnot.getId() + " is incomplete. Please wait for the validation job to finish and try again.");
                return;
            }
            if (DataValidationManager.isValidationOutdated(validation, _expAnnot, getUser()))
            {
                errors.reject(ERROR_MSG, "Data Validation Id " + _expAnnot.getId() + " is outdated. Please run a new validation job.");
                return;
            }
            else if (validation.getStatus().invalidSubmission())
            {
                errors.reject(ERROR_MSG, "Data is not valid for a ProteomeXchange submission.");
                return;
            }
            _validationStatus = DataValidationManager.getStatus(validation, getUser());
        }

        @Override
        public ModelAndView getView(PxActionsForm form, boolean reshow, BindException errors)
        {
            if(errors.getErrorCount() > 0)
            {
                if(!StringUtils.isBlank(_pxResponse))
                {
                    errors.addError(new LabKeyError(_pxResponse));
                }
                return new SimpleErrorView(errors, true);
            }

            _expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if(_expAnnot == null)
            {
                return new SimpleErrorView(errors);
            }

            if(!reshow)
            {
                form.setTestDatabase(true);
            }

            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/pxActions.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("ProteomeXchange Actions");
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("ProteomeXchange Actions");
        }

        @Override
        public boolean handlePost(PxActionsForm form, BindException errors) throws ProteomeXchangeServiceException, PxException
        {
            WritablePropertyMap map = PropertyManager.getEncryptedStore().getWritableProperties(ProteomeXchangeService.PX_CREDENTIALS, false);
            String pxUser = null;
            String pxPassword = null;
            if(map != null)
            {
                pxUser = map.get(ProteomeXchangeService.PX_USER);
                pxPassword = map.get(ProteomeXchangeService.PX_PASSWORD);
            }
            if(StringUtils.isBlank(pxUser))
            {
                errors.reject(ERROR_MSG, "Cannot find ProteomeXchange username.");
            }
            if(StringUtils.isBlank(pxPassword))
            {
                errors.reject(ERROR_MSG, "Cannot find ProteomeXchange password.");
            }
            if(StringUtils.isBlank(form.getMethod()))
            {
                errors.reject(ERROR_MSG, "Did not find a ProteomeXchange method in request.");
            }
            if(errors.getErrorCount() > 0)
            {
                return false;
            }

            PX_METHOD method = PX_METHOD.valueOf(form.getMethod());
            switch (method)
            {
                case GET_ID:
                    assignPxId(form.isTestDatabase(), form.isTestMode(), pxUser, pxPassword, errors);
                    break;
                case VALIDATE:
                    validatePxXml(form.isTestDatabase(), form.getChangeLog(), pxUser, pxPassword, errors);
                    break;
                case SUBMIT:
                    submitPxXml(form.isTestDatabase(), form.isTestMode(), pxUser, pxPassword, errors);
                    break;
                case UPDATE:
                    updatePxXml(form.isTestDatabase(), form.isTestMode(), form.getChangeLog(), pxUser, pxPassword, errors);
                    break;
                default: return false;
            }

            return errors.getErrorCount() == 0;
        }

        @Override
        public URLHelper getSuccessURL(PxActionsForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(PxActionsForm form)
        {
            return new HtmlView(
                    DIV("Sent request to " + form.getMethod(), ".  Request was successful.", BR(),
                        SPAN("Response from PX server: "), BR(),
                        DIV(at(style, "white-space: pre-wrap;margin:10px 0px 10px 0px;"),
                            _pxResponse),
                    DIV(LinkBuilder.labkeyLink("Back to folder", PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_expAnnot.getContainer())))));
        }

        private PxXml createPxXml(ExperimentAnnotations expAnnot, JournalExperiment je, Submission submission, Status validationStatus, String pxChanageLog, boolean submittingToPx) throws PxException
        {
            // Generate the PX XML
            int pxVersion = PxXmlManager.getNextVersion(je.getId());
            PxXmlWriter annWriter;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream())
            {
                PxExperimentAnnotations pxInfo = new PxExperimentAnnotations(expAnnot, je, submission, validationStatus);
                pxInfo.setPxChangeLog(pxChanageLog);
                pxInfo.setVersion(pxVersion);
                annWriter = new PxXmlWriter(baos, submittingToPx);
                annWriter.write(pxInfo);

                String xml = baos.toString(StandardCharsets.UTF_8);
                return new PxXml(je.getId(), xml, pxVersion, pxChanageLog);
            }
            catch (IOException e)
            {
                throw new PxException("Error creating PX XML.", e);
            }
        }

        private FileLike writePxXmlFile(String xmlString) throws PxException
        {
            FileLike xml = getLocalFile(getContainer(), "px.xml"); // TODO: Add date time stamp

            try (PrintWriter out = PrintWriters.getPrintWriter(xml.openOutputStream()))
            {
                out.write(xmlString);
            }
            catch (IOException e)
            {
                throw new PxException("Error writing PX XML.", e);
            }
            return xml;
        }

        public void assignPxId(boolean useTestDb, boolean testMode, String pxUser, String pxPassword, BindException errors) throws ProteomeXchangeServiceException
        {
            if(!StringUtils.isBlank(_expAnnot.getPxid()))
            {
                errors.reject(ERROR_MSG, "A PX ID is already assigned to the experiment.");
                return;
            }

            _pxResponse = ProteomeXchangeService.getPxIdResponse(useTestDb, pxUser, pxPassword);
            String pxid = ProteomeXchangeService.parsePxIdFromResponse(_pxResponse);
            if(pxid != null)
            {
                // Save the PX ID with the experiment.
                _expAnnot.setPxid(pxid);
                ExperimentAnnotationsManager.updatePxId(_expAnnot, pxid);
            }
            else
            {
                errors.reject(ERROR_MSG, "Could not parse PXD accession from the response.");
            }
        }

        private void validatePxXml(boolean useTestDb, String pxChangeLog, String pxUser, String pxPassword, BindException errors) throws PxException, ProteomeXchangeServiceException
        {
            FileLike xmlFile = writePxXmlFile(createPxXml(_expAnnot, _journalExperiment, _submission, _validationStatus, pxChangeLog, true).getXml());
            _pxResponse = ProteomeXchangeService.validatePxXml(xmlFile, useTestDb, pxUser, pxPassword);
            if(ProteomeXchangeService.responseHasErrors(_pxResponse))
            {
                errors.reject(ERROR_MSG, "PX XML is could not be validated. See response for details.");
            }
        }

        private void submitPxXml(boolean useTestDb, boolean testMode, String pxUser, String pxPassword, BindException errors) throws ProteomeXchangeServiceException, PxException
        {
            submitPxXml(useTestDb, testMode,null, pxUser, pxPassword, errors);
        }

        private void submitPxXml(boolean useTestDb, boolean testMode, String pxChangeLog, String pxUser, String pxPassword, BindException errors) throws ProteomeXchangeServiceException, PxException
        {
            if (_expAnnot.getPxid() == null)
            {
                errors.reject(ERROR_MSG, "Experiment does not have a PX ID. It cannot be submitted.");
                return;
            }
            PxXml pxXml = createPxXml(_expAnnot, _journalExperiment, _submission, _validationStatus, pxChangeLog, true);
            FileLike xmlFile = writePxXmlFile(pxXml.getXml());
            _pxResponse = ProteomeXchangeService.submitPxXml(xmlFile, useTestDb, pxUser, pxPassword);
            if(ProteomeXchangeService.responseHasErrors(_pxResponse))
            {
                errors.reject(ERROR_MSG, "PX XML could not be submitted. See response for details.");
            }
            else
            {
                PxXmlManager.save(pxXml, getUser());
            }
        }

        private void updatePxXml(boolean useTestDb, boolean testMode, String pxChangeLog, String pxUser, String pxPassword, BindException errors) throws PxException, ProteomeXchangeServiceException
        {
            if(StringUtils.isBlank(pxChangeLog))
            {
                errors.reject(ERROR_MSG, "Change log cannot be empty.");
                return;
            }
            submitPxXml(useTestDb, testMode, pxChangeLog, pxUser, pxPassword, errors);
        }

        private static FileLike getLocalFile(Container container, String fileName) throws PxException
        {
            // File.createTempFile()
            java.nio.file.Path fileRoot = FileContentService.get().getFileRootPath(container, FileContentService.ContentType.files);
            if(fileRoot == null)
            {
                throw new PxException("Error writing PX XML.  Could not find file root for container " + container);
            }
            if (FileUtil.hasCloudScheme(fileRoot))
            {
                PipeRoot root = PipelineService.get().getPipelineRootSetting(container);
                if (root != null)
                {
                    LocalDirectory localDirectory = LocalDirectory.create(root);
                    return localDirectory.getLocalDirectoryFile().resolveChild(fileName);
                }
                else
                {
                    throw new PxException("Error writing PX XML.  Pipeline root not found for container " + container);
                }
            }
            else
            {
                return FileSystemLike.wrapFile(fileRoot).resolveChild(fileName);
            }
        }
    }

    public static class PxExperimentAnnotations
    {
        private final ExperimentAnnotations _experimentAnnotations;
        private final JournalExperiment _journalExperiment;
        private final Submission _submission;
        private final Status _validationStatus;
        private String _pxChangeLog;
        private int _version;

        public PxExperimentAnnotations(ExperimentAnnotations experimentAnnotations, JournalExperiment journalExperiment, Submission submission, Status status)
        {
            _experimentAnnotations = experimentAnnotations;
            _journalExperiment = journalExperiment;
            _submission = submission;
            _validationStatus = status;
        }

        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public JournalExperiment getJournalExperiment()
        {
            return _journalExperiment;
        }

        public Submission getSubmission()
        {
            return _submission;
        }

        public Status getValidationStatus()
        {
            return _validationStatus;
        }

        public String getPxChangeLog()
        {
            return _pxChangeLog;
        }

        public void setPxChangeLog(String pxChangeLog)
        {
            _pxChangeLog = pxChangeLog;
        }

        public int getVersion()
        {
            return _version;
        }

        public void setVersion(int version)
        {
            _version = version;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ExportPxXmlAction extends SimpleStreamAction<PxActionsForm>
    {
        @Override
        public void render(PxActionsForm form, BindException errors, PrintWriter out) throws Exception
        {
            ExperimentAnnotations expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if(expAnnot == null)
            {
                out.write("Could not find a valid experiment. " + errors.getMessage());
            }

            JournalSubmission js = expAnnot.isJournalCopy() ? SubmissionManager.getSubmissionForJournalCopy(expAnnot)
                    : SubmissionManager.getNewestJournalSubmission(expAnnot);
            if (js == null)
            {
                out.write("Cannot find the submission request for " + (expAnnot.isJournalCopy() ? "copied " : "") + "experiment ID " + expAnnot.getId());
            }

            var dataValidation = DataValidationManager.getLatestValidation(expAnnot.getId(), getContainer());
            if (dataValidation != null)
            {
                if (!dataValidation.isComplete())
                {
                    out.write("Data validation (Id: " + dataValidation.getId() + ") is incomplete. Wait for it to complete and try again.");
                }
                else if (DataValidationManager.isValidationOutdated(dataValidation, expAnnot, getUser()))
                {
                    out.write("The last data validation (Id: " + dataValidation.getId() + ") is outdated.");
                }
                else
                {
                    var status = DataValidationManager.getStatus(dataValidation, getUser());
                    PxXmlWriter annWriter = new PxXmlWriter(out, false);
                    Submission submission = expAnnot.isJournalCopy() ? js.getSubmissionForCopiedExperiment(expAnnot.getId()) : js.getLatestCopiedSubmission();
                    PxExperimentAnnotations pxInfo = new PxExperimentAnnotations(expAnnot, js.getJournalExperiment(), submission, status);
                    pxInfo.setVersion(PxXmlManager.getNextVersion(js.getJournalExperimentId()));
                    pxInfo.setPxChangeLog(form.getChangeLog());
                    annWriter.write(pxInfo);
                }
            }
            else
            {
                out.write("No data validation rows were not found for experiment Id " + expAnnot.getId());
            }
        }
    }

    public static class PxActionsForm extends ExperimentIdForm
    {
        private boolean _testDatabase;
        private boolean _testMode;
        private String _changeLog;
        private String _method;

        public boolean isTestDatabase()
        {
            return _testDatabase;
        }

        public void setTestDatabase(boolean testDatabase)
        {
            _testDatabase = testDatabase;
        }

        public boolean isTestMode()
        {
            return _testMode;
        }

        public void setTestMode(boolean testMode)
        {
            _testMode = testMode;
        }

        public String getChangeLog()
        {
            return _changeLog;
        }

        public void setChangeLog(String changeLog)
        {
            _changeLog = changeLog;
        }

        public String getMethod()
        {
            return _method;
        }

        public void setMethod(String method)
        {
            _method = method;
        }
    }

    @RequiresPermission(AdminPermission.class)
    public static class PxXmlSummaryAction extends SimpleViewAction<PxActionsForm>
    {
        @Override
        public ModelAndView getView(PxActionsForm form, BindException errors) throws Exception
        {
            var expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (expAnnot == null)
            {
                return new SimpleErrorView(errors);
            }

            JournalSubmission js = expAnnot.isJournalCopy() ? SubmissionManager.getSubmissionForJournalCopy(expAnnot)
                    : SubmissionManager.getNewestJournalSubmission(expAnnot);
            if (js == null)
            {
                errors.reject(ERROR_MSG, "Cannot find a submission request for " + (expAnnot.isJournalCopy() ? " journal copy " : "") + "experiment ID: " + expAnnot.getId());
                return new SimpleErrorView(errors, true);
            }

            var dataValidation = DataValidationManager.getLatestValidation(expAnnot.getId(), getContainer());
            if (dataValidation != null)
            {
                if (!dataValidation.isComplete())
                {
                    return getDataValidationIncompleteView(dataValidation, false, expAnnot, getContainer());
                }
                else if (DataValidationManager.isValidationOutdated(dataValidation, expAnnot, getUser()))
                {
                    return getStartDataValidationView("The last data validation (Id: " + dataValidation.getId() + ") is outdated. Cannot get the PX XML summary.",
                            expAnnot, getContainer());
                }
                var status = DataValidationManager.getStatus(dataValidation, getUser());
                StringBuilder summaryHtml = new StringBuilder();
                PxHtmlWriter writer = new PxHtmlWriter(summaryHtml);
                Submission submission = expAnnot.isJournalCopy() ? js.getSubmissionForCopiedExperiment(expAnnot.getId()) : js.getLatestSubmission();
                if (submission == null)
                {
                    errors.reject(ERROR_MSG, "Could not find a " + (expAnnot.isJournalCopy() ? "copied" : "current") + " submission request for experiment Id: " + expAnnot.getId());
                    return new SimpleErrorView(errors);
                }
                PxExperimentAnnotations pxInfo = new PxExperimentAnnotations(expAnnot, js.getJournalExperiment(), submission, status);
                pxInfo.setPxChangeLog(form.getChangeLog());
                pxInfo.setVersion(PxXmlManager.getNextVersion(js.getJournalExperimentId()));
                writer.write(pxInfo);

                return new HtmlView(HtmlString.unsafe(summaryHtml.toString()));
            }
            else
            {
                return getStartDataValidationView("No data validation rows were not found for experiment Id " + expAnnot.getId() + ". Cannot get the PX XML summary.",
                        expAnnot, getContainer());
            }
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Summary of ProteomeXchange Information");
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class UpdatePxDetailsAction extends FormViewAction<PxDetailsForm>
    {
        private ExperimentAnnotations _experimentAnnotations;
        private JournalSubmission _journalSubmission;
        private Submission _submission;

        @Override
        public void validateCommand(PxDetailsForm form, Errors errors)
        {
            _experimentAnnotations = form.lookupExperiment();
            if(_experimentAnnotations == null)
            {
                errors.reject(ERROR_MSG, "Cannot find experiment with ID " + form.getId());
                return;
            }

            ensureCorrectContainer(getContainer(), _experimentAnnotations.getContainer(), getViewContext());

            if(!_experimentAnnotations.isJournalCopy())
            {
                errors.reject(ERROR_MSG, "Experiment is not a journal copy. Cannot update PX ID and other details.");
                return;
            }

            _journalSubmission = SubmissionManager.getSubmissionForJournalCopy(_experimentAnnotations);
            if (_journalSubmission == null)
            {
                errors.reject(ERROR_MSG, "Could not find the submission request for copied experiment Id: " + _experimentAnnotations.getId());
                return;
            }

            _submission = _journalSubmission.getSubmissionForCopiedExperiment(_experimentAnnotations.getId());
            if (_submission == null)
            {
                errors.reject(ERROR_MSG, "Could not find a submission request for copied experiment " + _experimentAnnotations.getId());
            }
        }

        @Override
        public ModelAndView getView(PxDetailsForm form, boolean reshow, BindException errors)
        {
            if(!reshow)
            {
               validateCommand(form, errors);
               if(errors.getErrorCount() > 0)
               {
                   return new SimpleErrorView(errors);
               }
               form.setPxId(_experimentAnnotations.getPxid());
               form.setIncompletePxSubmission(_submission.isIncompletePxSubmission());
            }

            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/updatePxDetails.jsp", form, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Update ProteomeXchange Details");
            return view;
        }

        @Override
        public boolean handlePost(PxDetailsForm form, BindException errors)
        {
            String pxid = form.getPxId();
            if(!StringUtils.isBlank(pxid) && !pxid.matches(ProteomeXchangeService.PXID))
            {
                errors.reject(ERROR_MSG, "Invalid ProteomeXchange ID");
                return false;
            }

            try(DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
            {
                _experimentAnnotations.setPxid(pxid);
                ExperimentAnnotationsManager.updatePxId(_experimentAnnotations, pxid);

                _submission.setIncompletePxSubmission(form.isIncompletePxSubmission());
                SubmissionManager.updateSubmission(_submission, getUser());

                transaction.commit();
            }
            return true;
        }

        @Override
        public URLHelper getSuccessURL(PxDetailsForm pxDetailsForm)
        {
            return PanoramaPublicController.getViewExperimentDetailsURL(_experimentAnnotations.getId(), _experimentAnnotations.getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Update ProteomeXchange Details");
        }
    }

    public static class PxDetailsForm extends ExperimentIdForm
    {
        private String _pxId;
        private boolean _incompletePxSubmission;

        public String getPxId()
        {
            return _pxId;
        }

        public void setPxId(String pxId)
        {
            _pxId = pxId;
        }

        public boolean isIncompletePxSubmission()
        {
            return _incompletePxSubmission;
        }

        public void setIncompletePxSubmission(boolean incompletePxSubmission)
        {
            _incompletePxSubmission = incompletePxSubmission;
        }
    }
    // ------------------------------------------------------------------------
    // END Actions for ProteomeXchange
    // ------------------------------------------------------------------------

    // ------------------------------------------------------------------------
    // BEGIN Actions for DataCite DOI assignment
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminOperationsPermission.class)
    public static class DoiOptionsAction extends SimpleViewAction<ExperimentIdForm>
    {
        private ExperimentAnnotations _expAnnot;

        @Override
        public ModelAndView getView(ExperimentIdForm form, BindException errors)
        {
            _expAnnot = form.lookupExperiment();
            if(_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find experiment with ID " + form.getId());
                return new SimpleErrorView(errors);
            }
            ensureCorrectContainer(getContainer(), _expAnnot.getContainer(), getViewContext());
            if(!_expAnnot.isJournalCopy())
            {
                // DOIs can only be assigned to data on Panorama Public
                errors.reject(ERROR_MSG, "DOIs can only be assigned to data in the Panorama Public project");
                return new SimpleErrorView(errors);
            }

            DOM.Renderable updateDoiForm = DIV(at(style, "margin-top:10px;"),FORM(at(method, "GET", action, new ActionURL(UpdateDoiAction.class, getContainer())),
                    SPAN(cl("labkey-form-label"), "DOI"),
                    INPUT(at(type, "hidden", name, "id", value, _expAnnot.getId())),
                    INPUT(at(type, "Text", name, "doi", value, _expAnnot.getDoi())),
                    SPAN(at(style, "margin:5px;")),
                    new ButtonBuilder("Submit").submit(true).build()));

            if(_expAnnot.hasDoi())
            {
                return new HtmlView(
                    DIV(DIV(
                        at(style, "margin-bottom:10px;"), "DOI assigned to the data is " + _expAnnot.getDoi()),
                        DIV(
                            LinkBuilder.simpleLink("Publish DOI", new ActionURL(PublishDoiAction.class, getContainer()).addParameter("id", _expAnnot.getId())).addClass("btn btn-default"),
                            SPAN(at(style, "margin:5px;")),
                            LinkBuilder.simpleLink("Delete DOI", new ActionURL(DeleteDoiAction.class, getContainer()).addParameter("id", _expAnnot.getId())).addClass("btn btn-default")
                        ),
                        updateDoiForm
                    ));
            }
            else
            {
                return new HtmlView(
                    DIV(
                        DIV(
                            LinkBuilder.simpleLink("Assign New DOI", getAssignDoiUrl(_expAnnot, getContainer(), false)).addClass("btn btn-default"),
                            SPAN(at(style, "margin:5px;")),
                            LinkBuilder.simpleLink("Assign New Test DOI", getAssignDoiUrl(_expAnnot, getContainer(), true)).addClass("btn btn-default")
                        ),
                        updateDoiForm
                    )
                );
            }
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("DOI Actions");
        }
    }

    private static ActionURL getAssignDoiUrl(ExperimentAnnotations expAnnot, Container container, boolean testMode)
    {
        return new ActionURL(AssignDoiAction.class, container).addParameter("id", expAnnot.getId()).addParameter("testMode", testMode);
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static abstract class DoiAction extends ConfirmAction<DoiForm>
    {
        ExperimentAnnotations _expAnnot;
        DataCiteException _exception;

        @Override
        public void validateCommand(DoiForm form, Errors errors)
        {
            _expAnnot = form.lookupExperiment();
            if(_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find experiment with ID " + form.getId());
                return;
            }
            ensureCorrectContainer(getContainer(), _expAnnot.getContainer(), getViewContext());
            if(!_expAnnot.isJournalCopy())
            {
                errors.reject(ERROR_MSG, "DOIs actions are only allowed on experiments in the Panorama Public project");
                return;
            }

            if (actionAllowedInLatestCopy())
            {
                JournalSubmission js = SubmissionManager.getSubmissionForJournalCopy(_expAnnot);
                if (js == null)
                {
                    errors.reject(ERROR_MSG, "Cannot find a submission request for copied experiement Id " + _expAnnot.getId());
                    return;
                }
                if (!js.isLatestExperimentCopy(_expAnnot.getId()))
                {
                    errors.reject(ERROR_MSG, "Experiment id " + _expAnnot.getId() + " is not the last copied submission. "
                            + getActionName(this.getClass()) + " is only allowed in the last copy of the submitted data");
                }
            }
        }

        protected boolean actionAllowedInLatestCopy()
        {
            return false;
        }

        @Override
        public boolean handlePost(DoiForm form, BindException errors)
        {
            if(errors.getErrorCount() > 0)
            {
                return false;
            }

            try
            {
                return doPost(form, errors);
            }
            catch (DataCiteException e)
            {
                _exception = e;
                LOG.error(e);
                return false;
            }
        }

        @Override
        public @NotNull URLHelper getSuccessURL(DoiForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(DoiForm form)
        {
            return new HtmlView(
                DIV(
                    getSuccessMessage(),
                    BR(),
                    DIV(
                        LinkBuilder.labkeyLink("Back to folder", PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_expAnnot.getContainer()))
                    )
                )
            );
        }

        protected abstract DOM.Renderable getSuccessMessage();
        protected abstract boolean doPost(DoiForm form, BindException errors) throws DataCiteException;

        @Override
        public ModelAndView getFailView(DoiForm form, BindException errors)
        {
            if(_exception != null)
            {
                return new HtmlView(_exception);
            }
            else
            {
                return super.getFailView(form, errors);
            }
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class AssignDoiAction extends DoiAction
    {
        private Doi _doi;

        @Override
        protected boolean actionAllowedInLatestCopy()
        {
            return true;
        }

        @Override
        public ModelAndView getConfirmView(DoiForm form, BindException errors)
        {
            return new HtmlView(DIV("Are you sure you want to assign a DOI with the DataCite ", SPAN(at(style, "font-weight:bold;color:red"), form.isTestMode() ? "Test" : "Live"), " API?"));
        }

        @Override
        public void validateCommand(DoiForm form, Errors errors)
        {
            super.validateCommand(form, errors);
            if(errors.getErrorCount() > 0)
            {
                return;
            }
            if(_expAnnot.hasDoi())
            {
                errors.reject(ERROR_MSG, "This data is already assigned a DOI: " + _expAnnot.getDoi());
            }
        }

        @Override
        protected HtmlString getSuccessMessage()
        {
            return HtmlString.of("DOI assigned: " + _expAnnot.getDoi() + "; State: " + _doi.getState() + "; Findable: " + _doi.isFindable());
        }

        @Override
        public boolean doPost(DoiForm form, BindException errors) throws DataCiteException
        {
            _doi = DataCiteService.create(form.isTestMode(), _expAnnot);
            _expAnnot.setDoi(_doi.getDoi());
            ExperimentAnnotationsManager.updateDoi(_expAnnot);
            return true;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class DeleteDoiAction extends DoiAction
    {
        private String _doi;
        @Override
        public ModelAndView getConfirmView(DoiForm form, BindException errors)
        {
            return new HtmlView(DIV("Are you sure you want to delete the DOI: " + _expAnnot.getDoi()));
        }

        @Override
        public void validateCommand(DoiForm form, Errors errors)
        {
            super.validateCommand(form, errors);
            if(errors.getErrorCount() > 0)
            {
                return;
            }
            if(!_expAnnot.hasDoi())
            {
                errors.reject(ERROR_MSG,"This data is not assigned a DOI");
            }
        }

        @Override
        protected HtmlString getSuccessMessage()
        {
            return HtmlString.of("DOI deleted: " + _doi);
        }

        @Override
        public boolean doPost(DoiForm form, BindException errors) throws DataCiteException
        {
            _doi = _expAnnot.getDoi();
            DataCiteService.delete(_expAnnot.getDoi());
            _expAnnot.setDoi(null);
            ExperimentAnnotationsManager.updateDoi(_expAnnot);
            return true;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class PublishDoiAction extends DoiAction
    {
        private JournalSubmission _journalSubmission;
        private DoiMetadata _metadata;

        @Override
        protected boolean actionAllowedInLatestCopy()
        {
            return true;
        }

        @Override
        public ModelAndView getConfirmView(DoiForm form, BindException errors)
        {
            return new HtmlView(DIV("Are you sure you want to publish the DOI: " + _expAnnot.getDoi(), BR(), _metadata.getHtmlString()));
        }

        @Override
        public void validateCommand(DoiForm form, Errors errors)
        {
            super.validateCommand(form, errors);
            if(errors.getErrorCount() > 0)
            {
                return;
            }
            _journalSubmission = SubmissionManager.getSubmissionForJournalCopy(_expAnnot);
            if (_journalSubmission == null)
            {
                errors.reject(ERROR_MSG, "Could not find a row in JournalExperiment for copied experiment " + _expAnnot.getId());
            }
            if(!_expAnnot.hasDoi())
            {
                errors.reject(ERROR_MSG,"This data is not assigned a DOI");
            }
            try
            {
                _metadata = DoiMetadata.from(_expAnnot);
            }
            catch (DataCiteException e)
            {
                errors.reject(ERROR_MSG, e.getMessage());
            }
        }

        @Override
        protected HtmlString getSuccessMessage()
        {
            return HtmlString.of("DOI published: " + _expAnnot.getDoi());
        }

        @Override
        public boolean doPost(DoiForm form, BindException errors) throws DataCiteException
        {
            DataCiteService.publish(_expAnnot);
            return true;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class UpdateDoiAction extends DoiAction
    {
        @Override
        public void validateCommand(DoiForm form, Errors errors)
        {
            super.validateCommand(form, errors);
            if(errors.getErrorCount() > 0)
            {
                return;
            }
            if(_expAnnot.getDoi() == null && StringUtils.isBlank(form.getDoi()))
            {
                errors.reject(ERROR_MSG,"Please enter a DOI");
            }
            if(_expAnnot.getDoi() != null && _expAnnot.getDoi().equals(form.getDoi()))
            {
                errors.reject(ERROR_MSG, "DOI entered is the same as the DOI already assigned to the experiment");
            }
        }

        @Override
        public ModelAndView getConfirmView(DoiForm form, BindException errors)
        {
            return _expAnnot.getDoi() != null ?
                   new HtmlView(DIV("This experiment is assigned the DOI: " + _expAnnot.getDoi() + " Are you sure you want to" +
                           (StringUtils.isBlank(form.getDoi()) ? " remove it?"
                                   : " overwrite it with: " + form.getDoi() + "?"),
                           BR(),
                           SPAN(at(style, "color:red; font-weight:bold;"), (StringUtils.isBlank(form.getDoi()) ?
                                   " The DOI " : " The old DOI"), " will NOT be deleted from DataCite.")))
                    : new HtmlView(DIV("Are you sure you want to set the DOI for this experiment to: " + form.getDoi() + "?"));
        }

        @Override
        protected HtmlString getSuccessMessage()
        {
            return HtmlString.of("DOI updated to: " + _expAnnot.getDoi());
        }

        @Override
        public boolean doPost(DoiForm form, BindException errors)
        {
            // TODO: If there is a DOI in the form we should check if it is valid.
            // All DOI related actions requires AdminOperationsPermission, so for now we assume that the admin knows what they are doing.
            _expAnnot.setDoi(StringUtils.isBlank(form.getDoi()) ? null : form.getDoi());
            ExperimentAnnotationsManager.updateDoi(_expAnnot);

            return true;
        }
    }

    public static class DoiForm extends ExperimentIdForm
    {
        private boolean _testMode;
        private String _method;

        private String _doi;

        public boolean isTestMode()
        {
            return _testMode;
        }

        public void setTestMode(boolean testMode)
        {
            _testMode = testMode;
        }

        public String getMethod()
        {
            return _method;
        }

        public void setMethod(String method)
        {
            _method = method;
        }

        public String getDoi()
        {
            return _doi;
        }

        public void setDoi(String doi)
        {
            _doi = doi;
        }
    }

    // ------------------------------------------------------------------------
    // END Actions for DataCite DOI assignment
    // ------------------------------------------------------------------------

    // ------------------------------------------------------------------------
    // BEGIN Actions for posting to Bluesky
    // ------------------------------------------------------------------------
    @RequiresPermission(AdminOperationsPermission.class)
    public static class PostToBlueskyOptionsAction extends SimpleViewAction<ExperimentIdForm>
    {
        @Override
        public ModelAndView getView(ExperimentIdForm form, BindException errors)
        {
            return new HtmlView(
                    DIV(
                            new ButtonBuilder("Post to Primary Account")
                                    .href(new ActionURL(PostToBlueskyAction.class, getContainer())
                                            .addParameter("id", form.getId()))
                                    .build(),
                            HtmlString.NBSP,
                            new ButtonBuilder("Post to Test Account")
                                    .href(new ActionURL(PostToBlueskyAction.class, getContainer())
                                            .addParameter("id", form.getId())
                                            .addParameter("testAccount", Boolean.TRUE))
                                    .build()
                    ));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Post to Bluesky");
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class PostToBlueskyAction extends ConfirmAction<BlueskyForm>
    {
        private ExperimentAnnotations _expAnnot;
        private BlueskyException _exception;
        private String _blueskyAtUri;

        @Override
        public void validateCommand(BlueskyForm form, Errors errors)
        {
            _expAnnot = form.lookupExperiment();
            if(_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find experiment with ID " + form.getId());
                return;
            }
            ensureCorrectContainer(getContainer(), _expAnnot.getContainer(), getViewContext());
            if(!_expAnnot.isJournalCopy())
            {
                errors.reject(ERROR_MSG, "Posting to Bluesky is only allowed on experiments in the Panorama Public project");
                return;
            }

            if (_expAnnot.getShortUrl() == null)
            {
                errors.reject(ERROR_MSG, "Cannot create a post on Bluesky for an experiment that does not have a short URL. (Experiment id: " + _expAnnot.getId() + ").");
                return;
            }

            JournalSubmission js = SubmissionManager.getSubmissionForJournalCopy(_expAnnot);
            if (js == null)
            {
                errors.reject(ERROR_MSG, "Cannot find a submission request for copied experiment Id " + _expAnnot.getId());
                return;
            }
            if (!js.isLatestExperimentCopy(_expAnnot.getId()))
            {
                errors.reject(ERROR_MSG, "Experiment id " + _expAnnot.getId() + " is not the last copied submission. "
                        + getActionName(this.getClass()) + " is only allowed in the last copy of the submitted data");
                return;
            }

            if (!_expAnnot.isPublic())
            {
                errors.reject(ERROR_MSG, "Cannot create a post on Bluesky for an experiment that is not public.");
            }
        }

        @Override
        public boolean handlePost(BlueskyForm form, BindException errors)
        {
            BlueskySettings settings = BlueskySettingsManager.getSettings();
            try
            {
                // Post to Bluesky
                _blueskyAtUri = BlueskyApiClient.getInstance().createPost(_expAnnot, settings, form.isTestAccount());
            }
            catch (BlueskyException e)
            {
                _exception = e;
                LOG.error(e.getMessage(), e);
                return false;
            }
            return true;
        }

        @Override
        public @NotNull URLHelper getSuccessURL(BlueskyForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getConfirmView(BlueskyForm form, BindException errors)
        {
            BlueskySettings settings = BlueskySettingsManager.getSettings();

            CatalogEntry entry = CatalogEntryManager.getApprovedEntryForExperiment(_expAnnot);
            ActionURL imageUrl = entry != null
                    ? PanoramaPublicController.getCatalogImageDownloadUrl(_expAnnot, entry.getImageFileName())
                    : new ActionURL(DownloadPanoramaLogoForBlueskyAction.class, getContainer());

            Renderable announcementDiv = DIV(cl("bluebox").at(style, "padding:25px;"),
                    DIV(BlueskyApiClient.getAnnouncement(settings, form.isTestAccount())),
                    DIV(IMG(at(src, imageUrl).at(width, 320).at(height, 180))),
                    DIV(at(style, "font-weight:bold;"), _expAnnot.getTitle()),
                    DIV(new LinkBuilder(_expAnnot.getShortUrl().renderShortURL())
                            .href(_expAnnot.getShortUrl().renderShortURL())
                            .clearClasses()
                            .build())
            );

            String blueskyAtUri = BlueskyLinksManager.getBlueskyUriForExperiment(_expAnnot);
            String account = settings.getAccount(form.isTestAccount());
            if (blueskyAtUri != null)
            {
                String webUrl = BlueskyApiClient.tryConvertToWebUrl(blueskyAtUri);
                return new HtmlView(
                        DIV("This data has already been announced on Bluesky at ",
                                        webUrl == null
                                                ? blueskyAtUri
                                                : new LinkBuilder((blueskyAtUri)).href(webUrl)
                                                .clearClasses()
                                                .build(),
                                        String.format(". Would you like to post the following message again to the account %s?", account),
                                announcementDiv,
                                DIV(new LinkBuilder("Clear saved post URL")
                                        .usePost()
                                        .href(new ActionURL(ClearSavedBlueskyUriAction.class, getContainer()).addParameter("id", _expAnnot.getId()))
                                        .build())
                                ));
            }
            else
            {
                return new HtmlView(
                        DIV(String.format("The following message will be posted to the Bluesky %saccount %s", form.isTestAccount() ? "test " : "", account),
                                BR(),
                                String.format("URL: %s", settings.getPostEndpoint()),
                                announcementDiv,
                                DIV("Are you sure you want to continue?")));
            }
        }
        @Override
        public ModelAndView getSuccessView(BlueskyForm form)
        {
            String webUrl = BlueskyApiClient.tryConvertToWebUrl(_blueskyAtUri);

            return new HtmlView(
                    DIV("Posted to Bluesky! ",
                            webUrl == null
                                    ? _blueskyAtUri
                                    : new LinkBuilder((_blueskyAtUri)).href(webUrl).clearClasses()
                                    .build(),
                            BR(),
                            DIV(new LinkBuilder("Back to folder").href(PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_expAnnot.getContainer())))));
        }

        @Override
        public ModelAndView getFailView(BlueskyForm form, BindException errors)
        {
            if(_exception != null)
            {
                return new HtmlView(_exception);
            }
            else
            {
                return super.getFailView(form, errors);
            }
        }
    }

    public static class BlueskyForm extends ExperimentIdForm
    {
        private boolean _testAccount;

        public boolean isTestAccount()
        {
            return _testAccount;
        }

        public void setTestAccount(boolean testAccount)
        {
            _testAccount = testAccount;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ClearSavedBlueskyUriAction extends FormHandlerAction<ExperimentIdForm>
    {
        @Override
        public void validateCommand(ExperimentIdForm form, Errors errors)
        {
            ExperimentAnnotations expAnnot = form.lookupExperiment();
            if(expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find experiment with ID " + form.getId());
            }
            ensureCorrectContainer(getContainer(), expAnnot.getContainer(), getViewContext());
            if (expAnnot.getShortUrl() == null)
            {
                errors.reject(ERROR_MSG, "Experiment Id " + expAnnot.getId() + " does not have a short access URL");
            }
        }

        @Override
        public boolean handlePost(ExperimentIdForm form, BindException errors)
        {
            BlueskyLinksManager.clearBlueskyUriForExperiment(form.lookupExperiment());
            return true;
        }

        @Override
        public URLHelper getSuccessURL(ExperimentIdForm experimentIdForm)
        {
            return PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(getContainer());
        }


    }
    // ------------------------------------------------------------------------
    // END Actions for posting to Bluesky
    // ------------------------------------------------------------------------


    // ------------------------------------------------------------------------
    // BEGIN Experiment annotation actions
    // ------------------------------------------------------------------------
    private static final String ADD_SELECTED_RUNS = "addSelectedRuns";
    private static final String SUBMITTER = "submitter";

    @RequiresPermission(InsertPermission.class)
    public class ShowNewExperimentAnnotationFormAction extends SimpleViewAction<NewExperimentAnnotationsForm>
    {

        @Override
        public ModelAndView getView(NewExperimentAnnotationsForm form, BindException errors)
        {
            DataRegion drg = createNewTargetedMsExperimentDataRegion(form, getViewContext());
            InsertView view = new InsertView(drg, errors);
            addExperimentViewDependencies(view);
            view.setTitle(TargetedMSExperimentWebPart.WEB_PART_NAME);
            view.setInitialValue(SUBMITTER, getUser().getUserId());
            List<PsiInstrumentParser.PsiInstrument> instruments = ExperimentAnnotationsManager.getContainerInstruments(getContainer(), getUser());
            if (!instruments.isEmpty())
            {
                view.setInitialValue("instrument", StringUtils.join(instruments.stream().map(PsiInstrumentParser.PsiInstrument::getName).collect(Collectors.toList()), ","));
            }
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Create Targeted MS Experiment");
        }
    }

    @RequiresPermission(InsertPermission.class)
    public class SaveNewExperimentAnnotationAction extends FormViewAction<NewExperimentAnnotationsForm>
    {
        private ExperimentAnnotations _expAnnot;

        @Override
        public void validateCommand(NewExperimentAnnotationsForm target, Errors errors)
        {
        }

        @Override
        public ModelAndView getView(NewExperimentAnnotationsForm form, boolean reshow, BindException errors)
        {
            // We are here either because handlePost failed or there were errors in the form (e.g. missing required values)
            ExperimentAnnotations expAnnot = form.getBean();

            if (expAnnot.getTitle() == null || expAnnot.getTitle().trim().isEmpty())
            {
                errors.reject(ERROR_MSG, "You must specify a title for the experiment");
            }

            DataRegion drg = createNewTargetedMsExperimentDataRegion(form, getViewContext());
            InsertView view = new InsertView(drg, errors);
            addExperimentViewDependencies(view);
            view.setTitle(TargetedMSExperimentWebPart.WEB_PART_NAME);
            if(reshow)
            {
                view.setInitialValues(ViewServlet.adaptParameterMap(form.getRequest().getParameterMap()));
            }
            return view;
        }

        @Override
        public boolean handlePost(NewExperimentAnnotationsForm form, BindException errors)
        {
            _expAnnot = form.getBean();

            if(ExperimentAnnotationsManager.getExperimentIncludesContainer(getContainer()) != null)
            {
                errors.reject(ERROR_MSG, "Failed to create new experiment.  Data in this folder is already part of an experiment.");
                return false;
            }

            if (!StringUtils.isBlank(_expAnnot.getPublicationLink()))
            {
                UrlValidator urlValidator = new UrlValidator(new String[]{"http", "https"});
                if (!urlValidator.isValid(form.getBean().getPublicationLink()))
                {
                    errors.reject(ERROR_MSG, "Publication Link does not appear to be valid. Links should begin with either http or https.");
                    return false;
                }
            }
            if(!StringUtils.isBlank(_expAnnot.getPubmedId()) && !_expAnnot.getPubmedId().matches(PUBMED_ID))
            {
                errors.reject(ERROR_MSG, "PubMed ID should be a 1 to 8 digit number.");
                return false;
            }

            // These two values are not set automatically in the form.  They have to be set explicitly.
            form.setAddSelectedRuns("true".equals(getViewContext().getRequest().getParameter(ADD_SELECTED_RUNS)));
            form.setDataRegionSelectionKey(getViewContext().getRequest().getParameter(DataRegionSelection.DATA_REGION_SELECTION_KEY));



            if (errors.getErrorCount() == 0)
            {

                try (DbScope.Transaction transaction = ExperimentService.get().ensureTransaction())
                {
                    // Create a new experiment
                    ExpExperiment experiment = ExperimentService.get().createExpExperiment(getContainer(), makeExpExperimentName(_expAnnot.getTitle()));
                    ensureUniqueLSID(experiment);
                    experiment.save(getUser());

                    // Create a new entry in panoramapublic.experimentannotations
                    _expAnnot.setExperimentId(experiment.getRowId());
                    _expAnnot.setContainer(experiment.getContainer());
                    _expAnnot = ExperimentAnnotationsManager.save(_expAnnot, getUser());

                    // Add all runs in the folder
                    List<? extends ExpRun> runsInFolder = ExperimentService.get().getExpRuns(getContainer(), null, null);
                    long[] runIds = new long[runsInFolder.size()];
                    int i = 0;
                    for(ExpRun run: runsInFolder)
                    {
                        runIds[i++] = run.getRowId();
                    }
                    ExperimentAnnotationsManager.addSelectedRunsToExperiment(experiment, runIds, getUser());

                    transaction.commit();
                }

                return true;
            }
            return false;
        }

        private String makeExpExperimentName(String name)
        {
            ColumnInfo nameCol = ExperimentService.get().getTinfoExperiment().getColumn(FieldKey.fromParts("Name"));
            if (nameCol != null)
            {
                // Truncate name to the max length allowed by Experiment.Name column.
                int maxNameLen = nameCol.getScale();
                if (name != null && name.length() > maxNameLen)
                {
                    String ellipsis = "...";
                    return name.substring(0, maxNameLen - ellipsis.length()) + ellipsis;
                }
            }

            return name;
        }

        private void ensureUniqueLSID(ExpExperiment experiment)
        {
            String lsid = ExperimentService.get().generateLSID(experiment.getContainer(), ExpExperiment.class, experiment.getName());
            int suffix = 1;
            while(ExperimentService.get().getExpExperiment(lsid) != null)
            {
                String name = experiment.getName() + "_" + suffix++;
                lsid =  ExperimentService.get().generateLSID(experiment.getContainer(), ExpExperiment.class, name);
            }
            experiment.setLSID(lsid);
        }

        @Override
        public URLHelper getSuccessURL(NewExperimentAnnotationsForm form)
        {
            if(_expAnnot != null && _expAnnot.getId() > 0)
            {
                return getViewExperimentDetailsURL(_expAnnot.getId(), getContainer());
            }
            else
                return form.getReturnUrlHelper();
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Create Targeted MS Experiment");
        }
    }

    public static DataRegion createNewTargetedMsExperimentDataRegion(NewExperimentAnnotationsForm form, ViewContext viewContext)
    {
        DataRegion drg = new ExperimentAnnotationsFormDataRegion(viewContext, form, DataRegion.MODE_INSERT);

        drg.addHiddenFormField(ActionURL.Param.returnUrl, viewContext.getRequest().getParameter(ActionURL.Param.returnUrl.name()));
        drg.addHiddenFormField(ADD_SELECTED_RUNS, Boolean.toString("true".equals(viewContext.getRequest().getParameter(ADD_SELECTED_RUNS))));

        for (String rowId : DataRegionSelection.getSelected(viewContext, false))
        {
            drg.addHiddenFormField(DataRegion.SELECT_CHECKBOX_NAME, rowId);
        }
        drg.addHiddenFormField(DataRegionSelection.DATA_REGION_SELECTION_KEY, viewContext.getRequest().getParameter(DataRegionSelection.DATA_REGION_SELECTION_KEY));

        // drg.addHiddenFormField(SUBMITTER, String.valueOf(viewContext.getUser().getUserId()));
        return drg;
    }

    public static class NewExperimentAnnotationsForm extends ExperimentAnnotationsForm implements DataRegionSelection.DataSelectionKeyForm
    {
        private boolean _addSelectedRuns;
        private String _dataRegionSelectionKey;

        public boolean isAddSelectedRuns()
        {
            return _addSelectedRuns;
        }

        public void setAddSelectedRuns(boolean addSelectedRuns)
        {
            _addSelectedRuns = addSelectedRuns;
        }

        @Override
        public String getDataRegionSelectionKey()
        {
            return _dataRegionSelectionKey;
        }

        @Override
        public void setDataRegionSelectionKey(String dataRegionSelectionKey)
        {
            _dataRegionSelectionKey = dataRegionSelectionKey;
        }
    }

    public static class ExperimentAnnotationsForm extends BeanViewForm<ExperimentAnnotations>
    {
        public ExperimentAnnotationsForm()
        {
            super(ExperimentAnnotations.class, PanoramaPublicManager.getTableInfoExperimentAnnotations());
        }
    }

    @RequiresPermission(ReadPermission.class)
    public class ShowExperimentAnnotationsAction extends SimpleViewAction<ViewExperimentAnnotationsForm>
    {
        @Override
        public ModelAndView getView(final ViewExperimentAnnotationsForm form, BindException errors)
        {
            ExperimentAnnotations exptAnnotations = ExperimentAnnotationsManager.get(form.getId());
            if (exptAnnotations == null)
            {
                throw new NotFoundException("Could not find experiment annotations with ID " + form.getId());
            }

            ExpExperiment experiment = exptAnnotations.getExperiment();
            if(experiment == null)
            {
                throw new NotFoundException("Could not find the base experiment experimentAnnotations with ID " + exptAnnotations.getId());
            }

            // Check container
            ensureCorrectContainer(getContainer(), exptAnnotations.getContainer(), getViewContext());


            // Experiment details
            TargetedMSExperimentWebPart experimentDetailsView = new TargetedMSExperimentWebPart(exptAnnotations, getViewContext(), true);
            experimentDetailsView.setFrame(WebPartView.FrameType.PORTAL);
            experimentDetailsView.setTitle(TargetedMSExperimentWebPart.WEB_PART_NAME);
            VBox result = new VBox(experimentDetailsView);

            // Published versions, if any
            Integer sourceExperimentId = exptAnnotations.isJournalCopy() ? exptAnnotations.getSourceExperimentId() : exptAnnotations.getId();
            if (sourceExperimentId != null)
            {
                var publishedVersionsView = getPublishedVersionsView(sourceExperimentId);
                if (publishedVersionsView != null)
                {
                    result.addView(publishedVersionsView);
                }
            }

            // If the data has been validated for a ProteomeXchange submission, show the summary of the last validation
            var latestValidation = DataValidationManager.getLatestValidation(exptAnnotations.getId(), getContainer());
            if (latestValidation != null && getContainer().hasPermission(getUser(), AdminPermission.class))
            {
                HtmlView details = getValidationSummary(DataValidationManager.getStatus(latestValidation, getUser()), exptAnnotations, false, getContainer(), getUser());
                VBox view = new VBox(details);
                LinkBuilder.Link viewAllLink = null;
                if (getViewContext().hasPermission(AdminOperationsPermission.class) && DataValidationManager.getValidationJobCount(exptAnnotations.getId()) > 1)
                {
                    ActionURL url = new ActionURL(ViewPxValidationsAction.class, getContainer()).addParameter("id", exptAnnotations.getId());
                    viewAllLink = LinkBuilder.labkeyLink("View All Validation Jobs", url).build();
                }
                view.addView(new HtmlView(DIV(at(style, "margin-top:15px;"),
                        getRerunDataValidationButton(exptAnnotations, getContainer()),
                        viewAllLink != null ? DIV(viewAllLink) : HtmlString.EMPTY_STRING
                        )));

                view.setTitle("Data Validation for ProteomeXchange");
                view.setFrame(WebPartView.FrameType.PORTAL);
                result.addView(view);
            }

            // Show a list of subfolders, if any
            List<Container> children = getAllSubfolders(exptAnnotations.getContainer());
            HtmlView subfoldersView = null;
            if(exptAnnotations.isIncludeSubfolders())
            {
                if(children.isEmpty())
                {
                   subfoldersView = new HtmlView(DIV(errorClass(),"Experiment is configured to include subfolders but no subfolders were found.",
                           BR(),
                           getExcludeSubfoldersButton(exptAnnotations).build()));
                }
                else
                {
                    subfoldersView = new HtmlView(DIV("This experiment includes data in the following subfolders:",
                            getSubfolderListHtml(exptAnnotations.getContainer(), children),
                            getExcludeSubfoldersButton(exptAnnotations).build()));
                }
            }
            else if(!children.isEmpty())
            {
                subfoldersView = new HtmlView(DIV("This folder contains " + children.size() + " subfolders. " +
                                "Data from the subfolders is not included in this experiment. Click the button below to include subfolders.",
                    BR(),
                    new ButtonBuilder("Include Subfolders")
                            .usePost()
                            .href(new ActionURL(IncludeSubFoldersInExperimentAction.class, getContainer()).addParameter("id", exptAnnotations.getId()))
                            .build()));
                
            }
            if(subfoldersView != null)
            {
                subfoldersView.setTitle("Subfolders");
                subfoldersView.setFrame(WebPartView.FrameType.PORTAL);
                result.addView(subfoldersView);
            }

            // List of runs in the experiment.
            PanoramaPublicRunListView runListView = PanoramaPublicRunListView.createView(getViewContext(), exptAnnotations);
            TableInfo tinfo = runListView.getTable();
            if(tinfo instanceof FilteredTable<?> filteredTable)
            {
                SQLFragment sql = new SQLFragment();

                sql.append("lsid IN (SELECT run.lsid FROM ");
                sql.append(ExperimentService.get().getTinfoExperimentRun(), "run").append(", ");
                sql.append(ExperimentService.get().getTinfoRunList(), "runlist").append(" ");
                sql.append("WHERE runlist.experimentId = ? AND runlist.experimentRunId = run.rowid) ");
                sql.add(experiment.getRowId());
                filteredTable.addCondition(sql);
            }
            result.addView(runListView);

            // Add a table of spectral libraries, if there are any
            List<ITargetedMSRun> runs = ExperimentAnnotationsManager.getTargetedMSRuns(exptAnnotations);
            TargetedMSService tmsSvc = TargetedMSService.get();
            if (runs.stream().anyMatch(run -> !tmsSvc.getLibraries(run).isEmpty()))
            {
                result.addView(new SpecLibView(getViewContext(), exptAnnotations));
            }

            if (!runs.isEmpty())
            {
                // Structural modifications
                List<Long> runIds = runs.stream().map(ITargetedMSRun::getId).collect(Collectors.toList());
                if (ModificationInfoManager.runsHaveStructuralModifications(runIds, getUser(), getContainer()))
                {
                    result.addView(new ModificationsView.StructuralModsView(getViewContext(), exptAnnotations));
                }
                // Isotope modifications
                if (ModificationInfoManager.runsHaveIsotopeModifications(runIds, getUser(), getContainer()))
                {
                    result.addView(new ModificationsView.IsotopeModsView(getViewContext(), exptAnnotations));
                }
            }

            // If this experiment has been submitted show the submission requests
            List<JournalSubmission> jsList = SubmissionManager.getAllJournalSubmissions(exptAnnotations);
            if (!jsList.isEmpty() && getContainer().hasPermission(getUser(), AdminPermission.class))
            {
                QuerySettings qSettings = new QuerySettings(getViewContext(), "Submission", "Submission");
                qSettings.setBaseFilter(new SimpleFilter(new SimpleFilter.InClause(FieldKey.fromParts("JournalExperimentId"),
                        jsList.stream().map(JournalSubmission::getJournalExperimentId).collect(Collectors.toList()))));
                QueryView submissionList = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), qSettings, errors);
                submissionList.setShowRecordSelectors(false);
                submissionList.setButtonBarPosition(DataRegion.ButtonBarPosition.TOP);
                submissionList.disableContainerFilterSelection();
                submissionList.setShowExportButtons(false);
                submissionList.setShowPagination(false);
                submissionList.setPrintView(false);
                VBox vBox = new VBox();
                vBox.setTitle("Submission");
                vBox.setFrame(WebPartView.FrameType.PORTAL);
                vBox.addView(submissionList);

                ActionURL url = PanoramaPublicController.getDataValidationCheckUrl(exptAnnotations.getId(), exptAnnotations.getContainer(), true);
                url.addReturnUrl(getViewExperimentDetailsURL(exptAnnotations.getId(), exptAnnotations.getContainer()));
                vBox.addView(new HtmlView(DIV(
                    LinkBuilder.labkeyLink("Validate for ProteomeXchange", url)
                )));

                result.addView(vBox);
            }

            // Display details of the Panorama Public data catalog entry for this experiment, if one exists
            if (CatalogEntryWebPart.canBeDisplayed(exptAnnotations, getUser()))
            {
                result.addView(new CatalogEntryWebPart(exptAnnotations, getUser()));
            }
            return result;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Targeted MS Experiment Details");
        }
    }

    public static class ExperimentAnnotationsDetails
    {
        private final ExperimentAnnotations _experimentAnnotations;
        private final JournalSubmission _lastSubmittedRecord;
        private final boolean _fullDetails;
        private boolean _canPublish;
        private String _version;
        private boolean _isCurrentVersion = true;
        private ActionURL _versionsUrl;
        private ExperimentAnnotations _journalCopy;

        public ExperimentAnnotationsDetails(User user, ExperimentAnnotations exptAnnotations, boolean fullDetails)
        {
            _experimentAnnotations = exptAnnotations;
            _fullDetails = fullDetails;

            Container c = _experimentAnnotations.getContainer();

            if (!_experimentAnnotations.isJournalCopy())
            {
                _lastSubmittedRecord = SubmissionManager.getNewestJournalSubmission(_experimentAnnotations);

                // Should see the "Submit" or "Resubmit" button only if
                // 1. User is an admin in the folder
                // 2. AND this is a NOT journal copy (i.e. a folder in the Panorama Public project)
                // 3. AND if this experiment has been copied to Panorama Public, the copy is not final (paper published and data public).
                _canPublish = c.hasPermission(user, AdminPermission.class) && (ExperimentAnnotationsManager.canSubmitExperiment(_experimentAnnotations, _lastSubmittedRecord));
                if (_lastSubmittedRecord != null)
                {
                    Submission lastCopiedSubmission = _lastSubmittedRecord.getLatestCopiedSubmission();
                    _journalCopy = lastCopiedSubmission != null ? ExperimentAnnotationsManager.get(lastCopiedSubmission.getCopiedExperimentId()) : null;
                }
            }
            else
            {
                _lastSubmittedRecord = SubmissionManager.getSubmissionForJournalCopy(_experimentAnnotations);
                _journalCopy = _experimentAnnotations;
            }

            if (_experimentAnnotations.isJournalCopy() && _experimentAnnotations.getSourceExperimentId() != null)
            {
                Integer maxVersion = ExperimentAnnotationsManager.getMaxVersionForExperiment(_experimentAnnotations.getSourceExperimentId());
                List<ExperimentAnnotations> publishedVersions = ExperimentAnnotationsManager.getPublishedVersionsOfExperiment(_experimentAnnotations.getSourceExperimentId());
                if (publishedVersions.size() > 1)
                {
                    // Display the version only if there is more than one version of this dataset on Panorama Public
                    _version = _experimentAnnotations.getStringVersion(maxVersion);
                    if (_experimentAnnotations.getDataVersion() != null && _experimentAnnotations.getDataVersion().equals(maxVersion))
                    {
                        // This is the current version; Display a link to see all published versions
                        _versionsUrl = new ActionURL(PanoramaPublicController.ShowPublishedVersions.class, _experimentAnnotations.getContainer());
                        _versionsUrl.addParameter("id", _experimentAnnotations.getId());
                    }
                    else
                    {
                        // This is not the current version; Display a link to the current version
                        ExperimentAnnotations maxExpt = publishedVersions.stream().filter(e -> e.getDataVersion() != null && e.getDataVersion().equals(maxVersion)).findFirst().orElse(null);
                        _versionsUrl = maxExpt != null ? PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(maxExpt.getContainer()) : null;
                        _isCurrentVersion = false;
                    }
                }
            }
        }
        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public boolean isFullDetails()
        {
            return _fullDetails;
        }

        public boolean isCanPublish()
        {
            return _canPublish;
        }

        public JournalSubmission getLastSubmittedRecord()
        {
            return _lastSubmittedRecord;
        }

        public boolean hasVersion()
        {
            return !StringUtils.isBlank(_version);
        }

        public String getVersion()
        {
            return _version;
        }

        public boolean hasVersionsLink()
        {
            return _versionsUrl != null;
        }

        public ActionURL getVersionsLink()
        {
            return _versionsUrl;
        }

        public boolean isCurrentVersion()
        {
            return _isCurrentVersion;
        }

        public boolean canAddPublishLink(User user)
        {
            return _experimentAnnotations.getContainer().hasOneOf(user, AdminPermission.class, PanoramaPublicSubmitterPermission.class)
                    && _lastSubmittedRecord != null && !_lastSubmittedRecord.hasPendingSubmission() // There is no pending submission request
                    && (!hasVersion() || isCurrentVersion()) // If this is a Panorama Public copy, and there are multiple versions, then this is the current version
                    && _journalCopy != null // There exists a copy of the data on Panorama Public
                    && !(_journalCopy.isPublic() && _journalCopy.hasCompletePublicationInfo());  // The copy is not already public with a PubMed Id
        }

        public String getPublishButtonText()
        {
            if (_journalCopy != null)
            {
                return !_journalCopy.isPublic()       ? "Make Public" :
                       !_journalCopy.isPublished()    ? "Add Publication" :
                       !_journalCopy.isPeerReviewed() ? "Edit Publication" :
                       !_journalCopy.hasPubmedId()    ? "Add PubMed ID" : "";
            }
            return "";
        }

        public @Nullable String getLabHeadName()
        {
            var labHeadName = _experimentAnnotations.getLabHeadName(); // User selected as the lab head in the experiment annotations
            if (labHeadName == null)
            {
                // If the lab head does not have an account on the server, the submitter can enter the lab head's name etc.
                // in the submission form. Check if this was the case.
                if (_experimentAnnotations.isJournalCopy())
                {
                    var js  = SubmissionManager.getSubmissionForJournalCopy(_experimentAnnotations);
                    labHeadName = js != null ? js.getLabHeadNameForCopy(_experimentAnnotations.getId()) : null;
                }
                else if (_lastSubmittedRecord != null)
                {
                    labHeadName = _lastSubmittedRecord.getLabHeadName();
                }
            }
            return labHeadName;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public class ShowPublishedVersions extends SimpleViewAction<IdForm>
    {
        @Override
        public ModelAndView getView(final IdForm form, BindException errors)
        {
            ExperimentAnnotations exptAnnotations = ExperimentAnnotationsManager.get(form.getId());
            if (exptAnnotations == null)
            {
                errors.reject(ERROR_MSG, "Could not find experiment annotations with Id " + form.getId());
                return new SimpleErrorView(errors, true);
            }

            // Check container
            ensureCorrectContainer(getContainer(), exptAnnotations.getContainer(), getViewContext());

            if (exptAnnotations.isJournalCopy() && exptAnnotations.getSourceExperimentId() == null)
            {
                errors.reject(ERROR_MSG, "SourceExperimentId was not set on the experiment " + exptAnnotations.getId());
                return new SimpleErrorView(errors, true);
            }

            VBox result = new VBox();
            int sourceExperimentId = exptAnnotations.isJournalCopy() ? exptAnnotations.getSourceExperimentId() : exptAnnotations.getId();
            var publishedVersionsView = getPublishedVersionsView(sourceExperimentId);
            result.addView(publishedVersionsView != null ? publishedVersionsView:
                    new HtmlView(DIV("Did not find any published versions related to the experiment " + exptAnnotations.getId())));
            result.addView(new HtmlView(PageFlowUtil.generateBackButton()));
            return result;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Published Versions");
        }
    }

    private @Nullable WebPartView<?> getPublishedVersionsView(int sourceExperimentId)
    {
        List<ExperimentAnnotations> publishedVersions = ExperimentAnnotationsManager.getPublishedVersionsOfExperiment(sourceExperimentId);
        if (!publishedVersions.isEmpty())
        {
            QuerySettings qSettings = new QuerySettings(getViewContext(), "PublishedVersions", PanoramaPublicSchema.TABLE_EXPERIMENT_ANNOTATIONS);
            qSettings.setBaseFilter(new SimpleFilter(new SimpleFilter(FieldKey.fromParts("SourceExperimentId"), sourceExperimentId)));

            List<FieldKey> columns = new ArrayList<>(List.of(FieldKey.fromParts("Version"), FieldKey.fromParts("Created"), FieldKey.fromParts("Link"), FieldKey.fromParts("Share")));
            if (publishedVersions.stream().anyMatch(ExperimentAnnotations::isPublished))
            {
                columns.add(FieldKey.fromParts("Citation"));
            }
            qSettings.setFieldKeys(columns);
            // Set the container filter to All Folders since we want to be able to see rows from other other containers that contain
            // copies of the source experiment. This should be OK since we are applying a filter on the SourceExperimentId
            qSettings.setContainerFilterName(ContainerFilter.Type.AllFolders.name());
            QueryView publishedList = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), qSettings, null);
            publishedList.setShowRecordSelectors(false);
            publishedList.setShowDetailsColumn(false);
            publishedList.setButtonBarPosition(DataRegion.ButtonBarPosition.NONE);
            publishedList.disableContainerFilterSelection();
            publishedList.setShowExportButtons(false);
            publishedList.setShowPagination(false);
            publishedList.setPrintView(false);
            VBox vBox = new VBox();
            vBox.setTitle("Published Versions");
            vBox.setFrame(WebPartView.FrameType.PORTAL);
            vBox.addView(publishedList);
            return vBox;
        }

        return null;
    }

    private static boolean isLibraryFolder(TargetedMSService.FolderType folderType)
    {
        return folderType == Library || folderType == LibraryProtein;
    }

    public static class ViewExperimentAnnotationsForm
    {
        private int _id;

        public int getId()
        {
            return _id;
        }

        public void setId(int id)
        {
            _id = id;
        }
    }

    public static void ensureCorrectContainer(Container requestContainer, Container expAnnotContainer, ViewContext viewContext)
    {
        if (!requestContainer.equals(expAnnotContainer))
        {
            ActionURL url = viewContext.cloneActionURL();
            url.setContainer(expAnnotContainer);
            throw new RedirectException(url);
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public class ShowUpdateExperimentAnnotationsAction extends SimpleViewAction<ExperimentAnnotationsForm>
    {
        @Override
        public ModelAndView getView(ExperimentAnnotationsForm form, BindException errors)
        {
            form.refreshFromDb();
            ExperimentAnnotations experimentAnnotations = form.getBean();
            if(experimentAnnotations == null)
            {
                throw new NotFoundException("Could not find requested experiment annotations");
            }
            ensureCorrectContainer(getContainer(), experimentAnnotations.getContainer(), getViewContext());

            UpdateView view = new UpdateView(new ExperimentAnnotationsFormDataRegion(getViewContext(), form, DataRegion.MODE_UPDATE), form, errors);
            addExperimentViewDependencies(view);

            view.setTitle(TargetedMSExperimentWebPart.WEB_PART_NAME);
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Update Targeted MS Experiment Details");
        }
    }

    private void addExperimentViewDependencies(DataView view)
    {
        view.addClientDependency(ClientDependency.fromPath("Ext4"));
        view.addClientDependency(ClientDependency.fromPath("internal/jQuery"));
        view.addClientDependency(ClientDependency.fromPath("/PanoramaPublic/css/bootstrap-tagsinput.css"));
        view.addClientDependency(ClientDependency.fromPath("PanoramaPublic/js/bootstrap-tagsinput.min.js"));
        view.addClientDependency(ClientDependency.fromPath("/PanoramaPublic/css/typeahead-examples.css"));
        view.addClientDependency(ClientDependency.fromPath("/PanoramaPublic/js/typeahead.bundle.min.js"));
    }

    @RequiresPermission(UpdatePermission.class)
    public class UpdateExperimentAnnotationsAction extends FormViewAction<ExperimentAnnotationsForm>
    {
        private int _experimentAnnotationsId;
        @Override
        public void validateCommand(ExperimentAnnotationsForm target, Errors errors)
        {}

        @Override
        public ModelAndView getView(ExperimentAnnotationsForm form, boolean reshow, BindException errors)
        {
            UpdateView view = new UpdateView(new ExperimentAnnotationsFormDataRegion(getViewContext(), form, DataRegion.MODE_UPDATE), form, errors);
            view.setTitle(TargetedMSExperimentWebPart.WEB_PART_NAME);
            addExperimentViewDependencies(view);
            return view;
        }

        @Override
        public boolean handlePost(ExperimentAnnotationsForm form, BindException errors) throws Exception
        {
            _experimentAnnotationsId = form.getBean().getId();
            ExperimentAnnotations exptAnnotations = ExperimentAnnotationsManager.get(_experimentAnnotationsId);
            if (exptAnnotations == null)
            {
                throw new NotFoundException("Could not find experiment with ID " + _experimentAnnotationsId);
            }

            // Check container
            ensureCorrectContainer(getContainer(), exptAnnotations.getContainer(), getViewContext());

            if(!StringUtils.isBlank(form.getBean().getPublicationLink()))
            {
                UrlValidator urlValidator = new UrlValidator(new String[] {"http", "https"});
                if(!urlValidator.isValid(form.getBean().getPublicationLink()))
                {
                    errors.reject(ERROR_MSG, "Publication Link does not appear to be valid. Links should begin with either http or https.");
                    return false;
                }
            }

            if(!StringUtils.isBlank(form.getBean().getPubmedId()) && !form.getBean().getPubmedId().matches(PUBMED_ID))
            {
                errors.reject(ERROR_MSG, "PubMed ID should be a 1 to 8 digit number");
                return false;
            }

            // User is updating the experiment metadata. If this data has already been submitted, and a PX ID was requested,
            // check that the new details entered are consistent with PX requirements.
            JournalSubmission je = SubmissionManager.getNewestJournalSubmission(exptAnnotations);
            if (je != null && je.getLatestSubmission().isPxidRequested())
            {
                List<String> missingFields = DataValidationManager.getMissingExperimentMetadataFields(form.getBean());
                if(!missingFields.isEmpty())
                {
                    missingFields.stream().forEach(err -> errors.reject(ERROR_MSG, err));
                    return false;
                }
            }

            form.doUpdate();
            return true;
        }

        @Override
        public ActionURL getSuccessURL(ExperimentAnnotationsForm form)
        {
            return getViewExperimentDetailsURL(_experimentAnnotationsId, getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Update Targeted MS Experiment");
        }
    }

    @RequiresPermission(DeletePermission.class)
    public static class DeleteSelectedExperimentAnnotationsAction extends ConfirmAction<SelectedIdsForm>
    {
        @Override
        public ModelAndView getConfirmView(SelectedIdsForm deleteForm, BindException errors)
        {
            setTitle("Confirm Delete Experiments");
            return FormPage.getView("/org/labkey/panoramapublic/view/expannotations/deleteExperimentAnnotations.jsp", deleteForm);
        }

        @Override
        public boolean handlePost(SelectedIdsForm deleteForm, BindException errors)
        {
            return deleteExperimentAnnotations(errors, deleteForm.getIds(), getUser());
        }

        @Override
        public void validateCommand(SelectedIdsForm deleteForm, Errors errors)
        {
        }

        @Override
        public @NotNull URLHelper getSuccessURL(SelectedIdsForm deleteExperimentAnnotationForm)
        {
            return getContainer().getStartURL(getUser());
        }
    }

    private static boolean deleteExperimentAnnotations(BindException errors, int[] experimentAnnotationIds, User user)
    {
        ExperimentAnnotations[] experimentAnnotations = new ExperimentAnnotations[experimentAnnotationIds.length];
        int i = 0;
        for(int experimentAnnotationId: experimentAnnotationIds)
        {
            ExperimentAnnotations exp = ExperimentAnnotationsManager.get(experimentAnnotationId);
            Container container = exp.getContainer();
            if(!container.hasPermission(user, DeletePermission.class))
            {
                errors.reject(ERROR_MSG, "You do not have permissions to delete experiments in folder " + container.getPath());
            }
            experimentAnnotations[i++] = exp;
        }

        if(!errors.hasErrors())
        {
            ExperimentService experimentService = ExperimentService.get();
            for(ExperimentAnnotations experiment: experimentAnnotations)
            {
                experimentService.deleteExpExperimentByRowId(experiment.getContainer(), user, experiment.getExperimentId());
            }
            return true;
        }
        return false;
    }

    public static class SelectedIdsForm extends ViewForm implements DataRegionSelection.DataSelectionKeyForm, SelectedExperimentIds
    {
        private String _dataRegionSelectionKey;

        @Override
        public int[] getIds()
        {
            return PageFlowUtil.toInts(DataRegionSelection.getSelected(getViewContext(), getDataRegionSelectionKey(), false));
        }

        @Override
        public String getDataRegionSelectionKey()
        {
            return _dataRegionSelectionKey;
        }

        @Override
        public void setDataRegionSelectionKey(String dataRegionSelectionKey)
        {
            _dataRegionSelectionKey = dataRegionSelectionKey;
        }
    }

    public interface SelectedExperimentIds
    {
        int[] getIds();
    }

    public static class DeleteExperimentAnnotationsForm extends ExperimentAnnotationsForm implements SelectedExperimentIds
    {
        @Override
        public int[] getIds()
        {
            return new int[]{this.getBean().getId()};
        }
    }

    @RequiresPermission(DeletePermission.class)
    public static class DeleteExperimentAnnotationsAction extends ConfirmAction<DeleteExperimentAnnotationsForm>
    {
        private ExperimentAnnotations _expAnnotations;

        @Override
        public ModelAndView getConfirmView(DeleteExperimentAnnotationsForm deleteForm, BindException errors)
        {
            setTitle("Confirm Delete Experiment");
            return FormPage.getView("/org/labkey/panoramapublic/view/expannotations/deleteExperimentAnnotations.jsp", deleteForm);
        }

        @Override
        public boolean handlePost(DeleteExperimentAnnotationsForm form, BindException errors)
        {
            // Check container
            ensureCorrectContainer(getContainer(), _expAnnotations.getContainer(), getViewContext());

            return deleteExperimentAnnotations(errors, form.getIds(), getUser());
        }

        @Override
        public void validateCommand(DeleteExperimentAnnotationsForm deleteForm, Errors errors)
        {
            int _experimentAnnotationsId = deleteForm.getBean().getId();
            _expAnnotations = ExperimentAnnotationsManager.get(_experimentAnnotationsId);
            if (_expAnnotations == null)
            {
                errors.reject(ERROR_MSG, "Could not find an experiment with ID "  + _experimentAnnotationsId);
            }
            else if(_expAnnotations.isJournalCopy() && _expAnnotations.isFinal())
            {
                errors.reject(ERROR_MSG, "Experiment cannot be deleted.  It is public and is associated with a publication.");
            }
        }

        @Override
        public @NotNull URLHelper getSuccessURL(DeleteExperimentAnnotationsForm deleteExperimentAnnotationForm)
        {
            return getContainer().getStartURL(getUser());
        }
    }

    @RequiresPermission(InsertPermission.class)
    public static class IncludeSubFoldersInExperimentAction extends FormViewAction<ExperimentForm>
    {
        private ExperimentAnnotations _expAnnot;
        private ActionURL _returnPublishExptUrl;

        @Override
        public ModelAndView getView(ExperimentForm form, boolean reshow, BindException errors)
        {
            // This action does not support GET requests. We should be here only if there are errors to show
            // We could extend FormHandlerAction instead of FormViewAction but we want a "Back to Folder" button
            // in the errors view instead of the default buttons we get with a SimpleErrorView.
            if (!errors.hasErrors())
            {
                errors.addError(new LabKeyError("This action does not support HTTP GET"));
            }

            if (_expAnnot != null)
            {
                VBox view = new VBox(new SimpleErrorView(errors, false));
                view.addView(new HtmlView(DIV(BR(), BR(), new ButtonBuilder("Back to Folder")
                        .href(PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_expAnnot.getContainer())))));
                return view;
            }
            else
            {
                return new SimpleErrorView(errors);
            }
        }

        @Override
        public void validateCommand(ExperimentForm form, Errors errors)
        {
            _expAnnot = form.lookupExperiment();
            if(_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Failed to lookup experiment annotations with ID " + form.getId());
                return;
            }

            ExpExperiment experiment = _expAnnot.getExperiment();
            if(experiment == null)
            {
                errors.reject(ERROR_MSG, "Failed to lookup base experiment for experimentAnnotations with ID " + _expAnnot.getTitle());
                return;
            }

            ensureCorrectContainer(getContainer(), experiment.getContainer(), getViewContext());

            if (ExperimentAnnotationsManager.hasExperimentsInSubfolders(_expAnnot.getContainer(), getUser()))
            {
                errors.reject(ERROR_MSG, "At least one of the subfolders contains an experiment. Cannot add subfolder data to this experiment.");
                return;
            }

            List<Container> allSubfolders = getAllSubfolders(_expAnnot.getContainer());
            if (allSubfolders.isEmpty())
            {
                errors.reject(ERROR_MSG, "No subfolders were found.");
                return;
            }

            List<Container> hiddenSubfolders = getHiddenFolders(allSubfolders, getUser());
            if (!hiddenSubfolders.isEmpty())
            {
                errors.reject(ERROR_MSG, "User needs read permissions in all the subfolders to be able to include them in the experiment.");
                return;
            }

            ActionURL returnUrl = form.getReturnActionURL();
            if (returnUrl != null)
            {
                String action = returnUrl.getAction();
                if(SpringActionController.getActionName(PublishExperimentAction.class).equals(action) ||
                        SpringActionController.getActionName(ResubmitExperimentAction.class).equals(action) ||
                        SpringActionController.getActionName(UpdateSubmissionAction.class).equals(action))
                {
                    _returnPublishExptUrl = returnUrl;
                }
            }
        }

        @Override
        public boolean handlePost(ExperimentForm form, BindException errors)
        {
            ExperimentAnnotationsManager.includeSubfoldersInExperiment(_expAnnot, getUser());

            // Add the Subfolders webpart if it is not already there
            String webpartName = "Subfolders";
            List<Portal.WebPart> parts = Portal.getParts(_expAnnot.getContainer(), DefaultFolderType.DEFAULT_DASHBOARD);
            boolean hasSubfolderPart = parts.stream().anyMatch(p -> webpartName.equals(p.getName()));

            if(!hasSubfolderPart)
            {
                WebPartFactory webPartFactory = Portal.getPortalPart(webpartName);
                if(webPartFactory != null)
                {
                    Portal.addPart(_expAnnot.getContainer(), DefaultFolderType.DEFAULT_DASHBOARD, webPartFactory, WebPartFactory.LOCATION_BODY);
                }
            }

            return true;
        }

        @Override
        public ActionURL getSuccessURL(ExperimentForm form)
        {
            return _returnPublishExptUrl != null ? _returnPublishExptUrl : getViewExperimentDetailsURL(_expAnnot.getId(), _expAnnot.getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Error Including Subfolders");
        }
    }

    @RequiresPermission(InsertPermission.class)
    public static class ExcludeSubFoldersInExperimentAction extends FormHandlerAction<ExperimentForm>
    {
        private ExperimentAnnotations _expAnnot;

        @Override
        public void validateCommand(ExperimentForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(ExperimentForm form, BindException errors)
        {
            _expAnnot = form.lookupExperiment();
            if(_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Failed to lookup experiment annotations with ID " + form.getId());
                return false;
            }

            ExpExperiment experiment = _expAnnot.getExperiment();
            if(experiment == null)
            {
                errors.reject(ERROR_MSG, "Failed to lookup base experiment for experimentAnnotations with ID " + _expAnnot.getTitle());
                return false;
            }

            ensureCorrectContainer(getContainer(), experiment.getContainer(), getViewContext());

            if(!experiment.getContainer().hasPermission(getUser(), InsertPermission.class))
            {
                errors.reject(ERROR_MSG, "User does not have permissions to perform the requested action.");
                return false;
            }

            ExperimentAnnotationsManager.excludeSubfoldersFromExperiment(_expAnnot, getUser());

            return true;
        }

        @Override
        public ActionURL getSuccessURL(ExperimentForm form)
        {
            return getViewExperimentDetailsURL(_expAnnot.getId(), getContainer());
        }
    }

    public static class ExperimentForm extends ReturnUrlForm
    {
        private Integer _id;

        public Integer getId()
        {
            return _id;
        }

        public void setId(Integer id)
        {
            _id = id;
        }

        public ExperimentAnnotations lookupExperiment()
        {
            return getId() == null ? null : ExperimentAnnotationsManager.get(getId());
        }
    }

    public static void configureRawDataTab(Portal.WebPart webPart, Container c, FileContentService service)
    {
        if (null != service)
        {
            Path fileRoot = service.getFileRootPath(c, FileContentService.ContentType.files);
            if (fileRoot != null)
            {
                Path rawFileDir = fileRoot.resolve(TargetedMSService.RAW_FILES_DIR);
                if (Files.exists(rawFileDir))
                {
                    // TODO:  Not sure this is required. This seems to already be set to @files/RawFiles.  In S3 folders, however,
                    // the "Customize Files" UI does not have any folder selected as "File Root".  But there are no errors.
                    String fileRootString = FileContentService.FILES_LINK + "/" + TargetedMSService.RAW_FILES_DIR + "/";
                    webPart.setProperty(FilesWebPart.FILE_ROOT_PROPERTY_NAME, fileRootString);
                }
            }
        }
    }

    /**
     * Action class for making data submitted to Panorama Public public
     * - A PubMed ID or publication link and citation can be added OR the data can be made public
     *   without any publication information.
     *   If a PubMed ID is provided, the citation in NLM format is determined using NCBI's Literature Citation Exporter.
     * - The DOI associated with the data is made "findable".
     * This action can be invoked by a folder administrator in the submitted folder in a user project. It can also be
     * invoked in the Panorama Public copy of the folder by users that have been assigned the PanoramaPublicSubmitterRole
     * in the copied folder (i.e. the users selected as the submitter and lab head).
     */
    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class MakePublicAction extends FormViewAction<PublicationDetailsForm>
    {
        private ExperimentAnnotations _expAnnot;
        private ExperimentAnnotations _copiedExperiment;
        private Journal _journal;
        private JournalSubmission _journalSubmission;
        private DataCiteException _doiError;
        private String _blueskyAtUri;
        private boolean _madePublic;
        private boolean _addedPublication;

        private boolean validateExperiment(PublicationDetailsForm form, Errors errors)
        {
            _expAnnot = form.lookupExperiment();
            if (_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find an experiment with Id " + form.getId());
                return false;
            }

            ensureCorrectContainer(getContainer(), _expAnnot.getContainer(), getViewContext());
            return true;
        }

        private ExperimentAnnotations getCopiedExperimentFor(ExperimentAnnotations expAnnot, Errors errors)
        {
            _journalSubmission = getJournalSubmissionFor(expAnnot, errors);
            if (_journalSubmission != null)
            {
                _journal = JournalManager.getJournal(_journalSubmission.getJournalId());
                if (_journal == null)
                {
                    errors.reject(ERROR_MSG, "Cannot find a journal with Id " + _journalSubmission.getJournalId());
                    return null;
                }

                if (_journalSubmission.hasPendingSubmission())
                {
                    errors.reject(ERROR_MSG, String.format("There is a pending re-submit request for this experiment on '%s'", _journal.getName()));
                    return null;
                }
                if (expAnnot.isJournalCopy())
                {
                    if (!_journalSubmission.isLatestExperimentCopy(_expAnnot.getId()))
                    {
                        errors.reject(ERROR_MSG, "Experiment Id " + _expAnnot.getId() + " is not the most recent copy of the data");
                        return null;
                    }
                    return expAnnot;
                }
                else
                {
                    Submission submission = _journalSubmission.getLatestSubmission();
                    ExperimentAnnotations copiedExperiment = submission != null ? ExperimentAnnotationsManager.get(submission.getCopiedExperimentId()) : null;
                    if (copiedExperiment == null)
                    {
                        errors.reject(ERROR_MSG, String.format("Cannot find a copy of experiment Id %d on '%s'", expAnnot.getId(), _journal.getName()));
                        return null;
                    }
                    return copiedExperiment;
                }
            }
            return null;
        }

        private JournalSubmission getJournalSubmissionFor(ExperimentAnnotations expAnnot, Errors errors)
        {
            JournalSubmission js = expAnnot.isJournalCopy() ? SubmissionManager.getSubmissionForJournalCopy(expAnnot)
                    : SubmissionManager.getNewestJournalSubmission(expAnnot);
            if (js == null)
            {
                errors.reject(ERROR_MSG, "Unable to find a submission request for"
                            + (expAnnot.isJournalCopy() ? " copied " : " ") +  "experiment Id " + expAnnot.getId());
            }
            return js;
        }

        @Override
        public ModelAndView getView(PublicationDetailsForm form, boolean reshow, BindException errors)
        {
            if (reshow)
            {
                if (errors.hasErrors())
                {
                    return _copiedExperiment != null ? getPublicationDetailsView(form, errors)
                            : new SimpleErrorView(errors, false);
                }

                return getConfirmView(form, errors);
            }

            if (!validateExperiment(form, errors))
            {
                return new SimpleErrorView(errors, false);
            }

            _copiedExperiment = getCopiedExperimentFor(_expAnnot, errors);
            if (_copiedExperiment == null)
            {
                return new SimpleErrorView(errors);
            }
            if (!canUpdatePublicationDetails(errors))
            {
                return new SimpleErrorView(errors);
            }

            // Only pre-populate the PubMed ID from the copied experiment if the form doesn't already
            // have one. The form may arrive pre-populated via the URL when the user clicks the
            // "Make Public" link in a notification message that includes a suggested publication.
            if (!form.hasPubmedId())
            {
                form.setPubmedId(_copiedExperiment.getPubmedId());
            }
            form.setLink(_copiedExperiment.getPublicationLink());
            form.setCitation(_copiedExperiment.getCitation());
            return getPublicationDetailsView(form, errors);
        }

        private ModelAndView getPublicationDetailsView(PublicationDetailsForm form, BindException errors)
        {
            PublicationDetailsBean bean = new PublicationDetailsBean(form, _copiedExperiment);
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/publicationDetails.jsp", bean, errors);
            view.setTitle("Publication Details");
            return view;
        }

        @NotNull
        private ModelAndView getConfirmView(PublicationDetailsForm form, BindException errors)
        {
            PublicationDetailsBean bean = new PublicationDetailsBean(form, _copiedExperiment);
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/confirmPublish.jsp", bean, errors);
            view.setTitle("Confirm Publication Details");
            return view;
        }

        @Override
        public void validateCommand(PublicationDetailsForm form, Errors errors)
        {
            if (!validateExperiment(form, errors))
            {
                return;
            }
            _copiedExperiment = getCopiedExperimentFor(_expAnnot, errors);
            if (_copiedExperiment == null)
            {
                return;
            }

            if (!canUpdatePublicationDetails(errors))
            {
                return;
            }

            if (!form.isUnpublished())
            {
                // User did not check the "Unpublished" checkbox so we need the publication details
                if (form.hasPubmedId())
                {
                    if(!form.getPubmedId().matches(PUBMED_ID))
                    {
                        errors.reject(ERROR_MSG, "PubMed ID should be a number with 1 to 8 digits");
                    }
                }
                else
                {
                    if (!form.hasLinkAndCitation())
                    {
                        errors.reject(ERROR_MSG, "Please provide either a PubMed ID or both a publication link and citation for the paper");
                        return;
                    }
                    UrlValidator urlValidator = new UrlValidator(new String[]{"http", "https"});
                    if (!urlValidator.isValid(form.getLink()))
                    {
                        errors.reject(ERROR_MSG, "Publication Link is not valid");
                    }
                }
                // Validation removed: no need to ensure that publication details entered in the form differ from the
                // publication details already associated with the experiment. The user may have entered the
                // correct PubMedID etc. when submitting but forgot to make the data public.
                // (See commit history for the original logic.)
            }
            else if (_copiedExperiment.isPublic())
            {
                // The "Unpublished" box was checked, but the data on Panorama Public is already public so nothing will change
                // as a result of this action
                errors.reject(ERROR_MSG, String.format("Data on %s at %s is already public",
                        _journal.getName(), _copiedExperiment.getShortUrl().renderShortURL()));
            }
        }

        private boolean canUpdatePublicationDetails(Errors errors)
        {
            if (_copiedExperiment.isPublic() && _copiedExperiment.hasCompletePublicationInfo())
            {
                errors.reject(ERROR_MSG, String.format("Data on %s at %s is already public and has complete publication details, including a PubMed ID",
                        _journal.getName(), _copiedExperiment.getShortUrl().renderShortURL()));
                return false;
            }
            return true;
        }

        @Override
        public boolean handlePost(PublicationDetailsForm form, BindException errors)
        {
            if (!form.isConfirmed())
            {
                if (form.hasPubmedId())
                {
                    Pair<String, String> linkAndCitation = NcbiPublicationSearchService.get().getPubMedLinkAndCitation(form.getPubmedId());
                    if (linkAndCitation != null)
                    {
                        form.setLink(linkAndCitation.first);
                        form.setCitation(linkAndCitation.second);
                    }
                    else
                    {
                        errors.reject(ERROR_MSG, "Unable to get a citation for PubMed ID: " + form.getPubmedId());
                    }
                }
                return false;
            }

            if (!_copiedExperiment.isPublic())
            {
                JournalManager.PublicDataUser publicDataUser = JournalManager.getPublicDataUser(_journal);

                makeFolderPublic(publicDataUser); // Make the folder public

                // If the "Raw Data" tab is displayed, add the data download information webpart
                if (publicDataUser != null)
                {
                    addDownloadDataWebpart(_copiedExperiment.getContainer());
                }

                // Publish the DOI, if one was assigned
                publishDoi();

                // Post to Bluesky
                postToBluesky();

                _madePublic = true;
            }

            if (!form.isUnpublished())
            {
                // Add the publication link and citation to the copied experiment
                _copiedExperiment.setPublicationLink(form.getLink());
                _copiedExperiment.setCitation(form.getCitation());
                if (form.hasPubmedId())
                {
                    _copiedExperiment.setPubmedId(form.getPubmedId());
                }
                ExperimentAnnotationsManager.save(_copiedExperiment, getUser());

                _addedPublication = true;
            }


            // TODO: announce to ProteomeXchange.  This will be added after updates to PX data validation process


            // Post to the message thread associated with this submission
            PanoramaPublicNotification.notifyDataPublished(_expAnnot, _copiedExperiment, _journal, _journalSubmission.getJournalExperiment(),
                    _doiError, _madePublic, _addedPublication, BlueskyApiClient.tryConvertToWebUrl(_blueskyAtUri), getUser());

            return true;
        }

        private void makeFolderPublic(JournalManager.PublicDataUser publicDataUser)
        {
            Container container = _copiedExperiment.getContainer();
            MutableSecurityPolicy newPolicy = new MutableSecurityPolicy(container, container.getPolicy());
            newPolicy.addRoleAssignment(SecurityManager.getGroup(Group.groupGuests), ReaderRole.class);
            if (publicDataUser != null)
            {
                newPolicy.addRoleAssignment(publicDataUser.getUser(), ReaderRole.class);
            }
            SecurityPolicyManager.savePolicy(newPolicy, User.getAdminServiceUser());
        }

        private void addDownloadDataWebpart(Container container)
        {
            String webpartName = PanoramaPublicModule.DOWNLOAD_DATA_INFO_WP;
            List<Portal.WebPart> parts = Portal.getParts(container, RAW_FILES_TAB);
            if (!parts.isEmpty())
            {
                if (!parts.stream().anyMatch(p -> webpartName.equals(p.getName())))
                {
                    WebPartFactory webPartFactory = Portal.getPortalPart(webpartName);
                    if(webPartFactory != null)
                    {
                        Portal.addPart(container, RAW_FILES_TAB, webPartFactory, WebPartFactory.LOCATION_BODY);
                    }
                }
            }
        }

        private void publishDoi()
        {
            try
            {
                DataCiteService.publishIfDraftDoi(_copiedExperiment);
            }
            catch (DataCiteException e)
            {
                _doiError = e;
            }
        }

        private void postToBluesky()
        {
            BlueskySettings settings = BlueskySettingsManager.getSettings();
            if (!settings.isAutopost())
            {
                logger.info("Auto-post to Bluesky is disabled. Unable to create a post for experiment Id {}", _expAnnot.getId());
                return;
            }
            try
            {
                _blueskyAtUri = BlueskyApiClient.getInstance().createPostIfNotExists(_expAnnot, settings, false);
            }
            catch (BlueskyException e)
            {
                logger.error("Unable to create a Bluesky post for experiment Id {}", _expAnnot.getId(), e);
            }
        }

        @Override
        public ModelAndView getSuccessView(PublicationDetailsForm form)
        {
            PublishSuccessViewBean bean = new PublishSuccessViewBean(_expAnnot.getContainer(), _copiedExperiment, _madePublic, _addedPublication, _journal.getName());
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/publish/publishSuccessView.jsp", bean);
            view.setTitle("Data Published");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public ActionURL getSuccessURL(PublicationDetailsForm form)
        {
            return null;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Publish Data");
        }
    }

    public static class PublicationDetailsBean
    {
        private final PublicationDetailsForm _form;
        private final String _accessUrl;
        private final boolean _isPublic;
        private final boolean _isPeerReviewed;
        private final DataLicense _license;

        private final String _experimentTitle;

        public PublicationDetailsBean(PublicationDetailsForm form, ExperimentAnnotations copiedExperiment)
        {
            _form = form;
            _isPublic = copiedExperiment.isPublic();
            _isPeerReviewed = copiedExperiment.isPeerReviewed();
            _accessUrl = copiedExperiment.getShortUrl().renderShortURL();
            _license = copiedExperiment.getDataLicense();
            _experimentTitle = copiedExperiment.getTitle();
        }

        public PublicationDetailsForm getForm()
        {
            return _form;
        }

        public boolean isPublic()
        {
            return _isPublic;
        }

        public boolean isPeerReviewed()
        {
            return _isPeerReviewed;
        }

        public String getAccessUrl()
        {
            return _accessUrl;
        }

        public DataLicense getLicense()
        {
            return _license;
        }

        public String getExperimentTitle()
        {
            return _experimentTitle;
        }
    }

    public static class PublishSuccessViewBean
    {
        private final Container _sourceContainer; // folder where the action was triggered. Could be the user's folder or the copy on Panorama Public.
        private final ExperimentAnnotations _copiedExperiment; // Copy of the experiment on Panorama Public.
        private final boolean _madePublic;
        private final boolean _addedPublication;
        private final String _journalName;

        public PublishSuccessViewBean(Container sourceContainer, ExperimentAnnotations copiedExperiment, boolean madePublic, boolean addedPublication,
                                      String journalName)
        {
            _sourceContainer = sourceContainer;
            _copiedExperiment = copiedExperiment;
            _madePublic = madePublic;
            _addedPublication = addedPublication;
            _journalName = journalName;
        }

        public Container getSourceContainer()
        {
            return _sourceContainer;
        }

        public ExperimentAnnotations getCopiedExperiment()
        {
            return _copiedExperiment;
        }

        public boolean madePublic()
        {
            return _madePublic;
        }

        public boolean addedPublication()
        {
            return _addedPublication;
        }

        public String getJournalName()
        {
            return _journalName;
        }

        public String getAccessUrl()
        {
            return _copiedExperiment.getShortUrl().renderShortURL();
        }
    }

    public static class PublicationDetailsForm extends ExperimentIdForm
    {
        private String _link;
        private String _citation;
        private String _pubmedId;
        private boolean _unpublished;
        private boolean _confirmed;

        public String getLink()
        {
            return _link;
        }

        public void setLink(String link)
        {
            _link = link;
        }

        public String getCitation()
        {
            return _citation;
        }

        public HtmlString getHtmlCitation()
        {
            return ExperimentAnnotations.getHtmlCitation(_citation);
        }

        public void setCitation(String citation)
        {
            _citation = citation;
        }

        public String getPubmedId()
        {
            return _pubmedId;
        }

        public void setPubmedId(String pubmedId)
        {
            _pubmedId = pubmedId;
        }

        public boolean isUnpublished()
        {
            return _unpublished;
        }

        public void setUnpublished(boolean unpublished)
        {
            _unpublished = unpublished;
        }

        public boolean isConfirmed()
        {
            return _confirmed;
        }

        public void setConfirmed(boolean confirmed)
        {
            _confirmed = confirmed;
        }

        public boolean hasPubmedId()
        {
            return !StringUtils.isBlank(_pubmedId);
        }

        public boolean hasLinkAndCitation()
        {
            return !(StringUtils.isBlank(_link) || StringUtils.isBlank(_citation));
        }
    }

    public static abstract class PanoramaPublicExperimentAction<T extends ExperimentIdForm> extends FormViewAction<T>
    {
        protected ExperimentAnnotations _expAnnot;

        protected abstract ModelAndView getModelAndView(T form, boolean reshow, BindException errors);
        protected abstract void validatePostCommand(T form, Errors errors);

        private boolean validateExperiment(T form, Errors errors)
        {
            _expAnnot = form.lookupExperiment();
            if (_expAnnot == null)
            {
                errors.reject(ERROR_MSG, "Cannot find an experiment with Id " + form.getId());
                return false;
            }

            ensureCorrectContainer(getContainer(), _expAnnot.getContainer(), getViewContext());
            return true;
        }

        @Override
        public ModelAndView getView(T form, boolean reshow, BindException errors)
        {
            if (!validateExperiment(form, errors))
            {
                return new SimpleErrorView(errors, false);
            }

            return getModelAndView(form, reshow, errors);
        }

        @Override
        public void validateCommand(T form, Errors errors)
        {
            if (!validateExperiment(form, errors))
            {
                return;
            }

            validatePostCommand(form, errors);
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class EditSpecLibInfoAction extends PanoramaPublicExperimentAction<EditSpecLibInfoForm>
    {
        private SpecLibInfo _specLibInfo;
        private SpectralLibrary _spectralLibrary;

        @Override
        public ModelAndView getModelAndView(EditSpecLibInfoForm form, boolean reshow, BindException errors)
        {
            if (!reshow)
            {
                _spectralLibrary = getLibrary(form, errors);
                if (_spectralLibrary != null)
                {
                    form.setSpecLibId(_spectralLibrary.getId());
                }
                _specLibInfo = getSpecLibInfo(form, errors);
                if (errors.hasErrors())
                {
                    return new SimpleErrorView(errors);
                }

                if ( _specLibInfo != null)
                {
                    form.setSpecLibInfoId(_specLibInfo.getId());
                    if (_specLibInfo.getSourceType() != null)
                    {
                        form.setSourceType(_specLibInfo.getSourceType().name());
                    }
                    form.setSourceUrl(_specLibInfo.getSourceUrl());
                    form.setSourceAccession(_specLibInfo.getSourceAccession());
                    form.setSourceUsername(_specLibInfo.getSourceUsername());
                    form.setSourcePassword(_specLibInfo.getSourcePassword());
                    if (_specLibInfo.getDependencyType() != null)
                    {
                        form.setDependencyType(_specLibInfo.getDependencyType().name());
                    }
                }
            }

            if (_spectralLibrary == null)
            {
                return new SimpleErrorView(errors);
            }

            JspView view = new JspView<>("/org/labkey/panoramapublic/view/editSpecLibInfo.jsp", new SpecLibInfoBean(form, _spectralLibrary), errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Edit Spectral Library Information");
            return view;
        }

        private SpecLibInfo getSpecLibInfo(EditSpecLibInfoForm form, Errors errors)
        {
            SpecLibInfo specLibInfo = null;
            if (form.getSpecLibInfoId() != null)
            {
                specLibInfo = SpecLibInfoManager.get(form.getSpecLibInfoId(), getContainer());
                if (specLibInfo == null)
                {
                    errors.reject(ERROR_MSG, "Could not find a row in SpecLibInfo for Id: " + form.getSpecLibInfoId());
                }
            }
            return specLibInfo;
        }

        private SpectralLibrary getLibrary(EditSpecLibInfoForm form, Errors errors)
        {
            var spectralLibrary = SpecLibInfoManager.getSpectralLibrary(form.getSpecLibId(),
                    null, // Do not use the container in the request as the library may be in a subfolder if the
                                  // ExperimentAnnotations is configured to include subfolders.
                    getUser());
            if (spectralLibrary == null)
            {
                errors.reject(ERROR_MSG, "Could not find a spectral library with Id: " + form.getSpecLibId());
                return null;
            }
            var run = spectralLibrary.getRun(getUser());
            if (run == null)
            {
                errors.reject(ERROR_MSG, String.format("Could not find the Skyline document (Id: %d) linked to the spectral library with Id: %d",
                        spectralLibrary.getRunId(), spectralLibrary.getId()));
                return null;
            }
            if (!ExperimentAnnotationsManager.getTargetedMSRuns(_expAnnot).stream().anyMatch(r -> run.getId() == r.getId()))
            {
                errors.reject(ERROR_MSG, String.format("Skyline document (Id: %d) that contains the spectral library (Id: %d) does not belong to the " +
                                "experiment (Id: %d) in the folder '%s'",
                        run.getId(), spectralLibrary.getId(), _expAnnot.getId(), run.getContainer().getPath()));
                return null;
            }
            if (!run.getContainer().hasPermission(getUser(), UpdatePermission.class))
            {
                errors.reject(ERROR_MSG, String.format("You do not have permissions to add details for spectral library (Id: %d) in the folder '%s'",
                        spectralLibrary.getId(), run.getContainer().getPath()));
                return null;
            }

            return spectralLibrary;
        }

        @Override
        public void validatePostCommand(EditSpecLibInfoForm form, Errors errors)
        {
            _specLibInfo = getSpecLibInfo(form, errors);
            _spectralLibrary = getLibrary(form, errors);
            if (errors.hasErrors())
            {
                return;
            }

            if (_specLibInfo != null && !_specLibInfo.getLibraryKey().equals(_spectralLibrary.getKey()))
            {
                errors.reject(ERROR_MSG, String.format("Saved library key '%s' does not match the key '%s' for spectral library with Id: %d",
                        _specLibInfo.getLibraryKey(), _spectralLibrary.getKey(), _spectralLibrary.getId()));
                return ;
            }
            if (form.getSourceType() == null)
            {
                errors.reject(ERROR_MSG, "A value for Library Source is required");
            }
            else
            {
                var sourceType = SpecLibSourceType.getForName(form.getSourceType());
                if (sourceType == null)
                {
                    errors.reject(ERROR_MSG, "Invalid value for Library Source: " + form.getSourceType());
                }
                else if (sourceType == SpecLibSourceType.PUBLIC_LIBRARY)
                {
                    var libraryUrl = form.getSourceUrl();
                    if (StringUtils.isBlank(libraryUrl))
                    {
                        errors.reject(ERROR_MSG, "Source URL for a publicly available library cannot be blank");
                    }
                    else
                    {
                        UrlValidator urlValidator = new UrlValidator(new String[]{"http", "https"});
                        if (!urlValidator.isValid(libraryUrl))
                        {
                            errors.reject(ERROR_MSG, "Source URL for library is not valid");
                        }
                    }
                }
                else if (sourceType == SpecLibSourceType.OTHER_REPOSITORY)
                {
                    // We should at least have an accession / identifier
                    var accession = form.getSourceAccession();
                    if (StringUtils.isBlank(accession))
                    {
                        errors.reject(ERROR_MSG, "Accession / identifier of the data in the other repository cannot be blank");
                    }
                    else if (!validAccession(accession))
                    {
                        errors.reject(ERROR_MSG, "Invalid accession. Accepted accessions are ProteomeXchange IDs (e.g. PXD000001)" +
                                ", MassIVE identifiers (e.g. MSV000000001) or PeptideAtlas identifiers (e.g. PASS00001)");
                    }
                    if (!StringUtils.isBlank(form.getSourceUsername()) && StringUtils.isBlank(form.getSourcePassword()))
                    {
                        // Require a password if a username was entered. We do not display the previously saved password in the
                        // form. User has to re-enter it each time they edit the details.
                        errors.reject(ERROR_MSG, "Password to access data in the other repository cannot be blank");
                    }
                }
            }

            if (form.getDependencyType() == null)
            {
                errors.reject(ERROR_MSG, "A value for Dependency Type is required");
            }
            else if (SpecLibDependencyType.getFromName(form.getDependencyType()) == null)
            {
                errors.reject(ERROR_MSG, "Invalid value for Dependency Type: " + form.getDependencyType());
            }
        }

        public static final String PXD = "^PXD[0-9]{6}$";
        private static final String MASSIVE_ID = "^MSV[0-9]{9}$";
        private static final String PEPTIDEATLAS_ID = "^PASS[0-9]{5}$";
        private boolean validAccession(@NotNull String accession)
        {
            return accession.matches(PXD) || accession.matches(MASSIVE_ID) || accession.matches(PEPTIDEATLAS_ID);
        }

        @Override
        public boolean handlePost(EditSpecLibInfoForm form, BindException errors)
        {
            if (errors.getErrorCount() > 0)
            {
                return false;
            }

            if (_specLibInfo != null)
            {
                copyValues(_specLibInfo, form);
                try (DbScope.Transaction transaction = PanoramaPublicSchema.getSchema().getScope().ensureTransaction())
                {
                    _specLibInfo = SpecLibInfoManager.update(_specLibInfo, getUser());
                    DataValidationManager.specLibInfoChanged(_expAnnot, _specLibInfo, getUser());
                    transaction.commit();
                }
            }
            else
            {
                var specLibInfo = new SpecLibInfo();
                specLibInfo.setExperimentAnnotationsId(form.getId());
                specLibInfo.setName(_spectralLibrary.getName());
                specLibInfo.setFileNameHint(_spectralLibrary.getFileNameHint());
                specLibInfo.setSkylineLibraryId(_spectralLibrary.getSkylineLibraryId());
                specLibInfo.setRevision(_spectralLibrary.getRevision());
                specLibInfo.setLibraryType(_spectralLibrary.getLibraryType());
                copyValues(specLibInfo, form);
                try (DbScope.Transaction transaction = PanoramaPublicSchema.getSchema().getScope().ensureTransaction())
                {
                    specLibInfo = SpecLibInfoManager.save(specLibInfo, getUser());
                    DataValidationManager.specLibInfoAdded(_expAnnot, specLibInfo, getUser());
                    transaction.commit();
                }
            }

            return true;
        }

        private void copyValues(SpecLibInfo specLibInfo, EditSpecLibInfoForm form)
        {
            specLibInfo.setSourceType(SpecLibSourceType.getForName(form.getSourceType()));
            specLibInfo.setSourceUrl(form.getSourceUrl());
            specLibInfo.setSourceAccession(form.getSourceAccession());
            specLibInfo.setSourceUsername(form.getSourceUsername());
            specLibInfo.setSourcePassword(form.getSourcePassword());
            specLibInfo.setDependencyType(SpecLibDependencyType.getFromName(form.getDependencyType()));
        }

        @Override
        public URLHelper getSuccessURL(EditSpecLibInfoForm form)
        {
            return form.getReturnActionURL(getViewExperimentDetailsURL(form.getId(), getContainer()));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Edit Spectral Library Information");
        }
    }

    public static class SpecLibInfoBean
    {
        private final SpectralLibrary _library;
        private final EditSpecLibInfoForm _form;


        public SpecLibInfoBean(EditSpecLibInfoForm form, SpectralLibrary library)
        {
            _library = library;
            _form = form;
        }

        public EditSpecLibInfoForm getForm()
        {
            return _form;
        }

        public SpectralLibrary getLibrary()
        {
            return _library;
        }
    }

    public static class EditSpecLibInfoForm extends ExperimentIdForm
    {
        private long _specLibId; // row id from targetedms.spectrumlibrary table
        private Integer _specLibInfoId; // row id from the panoramapublic.speclibinfo table

        private String _sourceType;
        private String _sourceUrl;
        private String _sourceAccession;
        private String _sourceUsername;
        private String _sourcePassword;

        private String _dependencyType;

        public long getSpecLibId()
        {
            return _specLibId;
        }

        public void setSpecLibId(long specLibId)
        {
            _specLibId = specLibId;
        }

        public Integer getSpecLibInfoId()
        {
            return _specLibInfoId;
        }

        public void setSpecLibInfoId(Integer specLibInfoId)
        {
            _specLibInfoId = specLibInfoId;
        }

        public String getSourceUrl()
        {
            return _sourceUrl;
        }

        public void setSourceUrl(String sourceUrl)
        {
            _sourceUrl = sourceUrl;
        }

        public String getSourceType()
        {
            return _sourceType;
        }

        public void setSourceType(String sourceType)
        {
            _sourceType = sourceType;
        }

        public String getSourceAccession()
        {
            return _sourceAccession;
        }

        public void setSourceAccession(String sourceAccession)
        {
            _sourceAccession = sourceAccession;
        }

        public String getSourceUsername()
        {
            return _sourceUsername;
        }

        public void setSourceUsername(String sourceUsername)
        {
            _sourceUsername = sourceUsername;
        }

        public String getSourcePassword()
        {
            return _sourcePassword;
        }

        public void setSourcePassword(String sourcePassword)
        {
            _sourcePassword = sourcePassword;
        }

        public String getDependencyType()
        {
            return _dependencyType;
        }

        public void setDependencyType(String dependencyType)
        {
            _dependencyType = dependencyType;
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class DeleteSpecLibInfoAction extends PanoramaPublicExperimentAction<DeleteSpecLibInfoForm>
    {
        private SpecLibInfo _specLibInfo;

        @Override
        protected ModelAndView getModelAndView(DeleteSpecLibInfoForm form, boolean reshow, BindException errors)
        {
            if (errors.hasErrors())
            {
                return new SimpleErrorView(errors);
            }
            errors.reject(ERROR_MSG, "Action does not support GET requests");
            return new SimpleErrorView(errors);
        }

        @Override
        protected void validatePostCommand(DeleteSpecLibInfoForm form, Errors errors) {}

        @Override
        public boolean handlePost(DeleteSpecLibInfoForm form, BindException errors) throws Exception
        {
            _specLibInfo = SpecLibInfoManager.getSpecLibInfo(form.getSpecLibInfoId());
            if (_specLibInfo == null)
            {
                errors.reject(ERROR_MSG, "Could not find saved spectral library information with Id " + form.getSpecLibInfoId());
                return false;
            }
            if (_specLibInfo.getExperimentAnnotationsId() != form.getId())
            {
                // It is enough to check that the experimentAnnotationsId in the form matches the id saved with the spec lib info.
                // The container check on the ExperimentAnnotations has already happened in the super class - PanoramaPublicExperimentAction.validateCommand()
                errors.reject(ERROR_MSG, String.format("Spectral library information with Id %d does not belong to experiment Id %d ",
                        form.getSpecLibInfoId(), form.getId()));
                return false;
            }

            SpecLibInfoManager.deleteSpecLibInfo(_specLibInfo, _expAnnot, getUser());

            return true;
        }

        @Override
        public URLHelper getSuccessURL(DeleteSpecLibInfoForm form)
        {
            return form.getReturnActionURL(getViewExperimentDetailsURL(form.getId(), getContainer()));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Delete Spectral Library Information");
        }
    }

    public static class DeleteSpecLibInfoForm extends ExperimentIdForm
    {
        private int _specLibInfoId;

        public int getSpecLibInfoId()
        {
            return _specLibInfoId;
        }

        public void setSpecLibInfoId(int specLibInfoId)
        {
            _specLibInfoId = specLibInfoId;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class ViewSpecLibAction extends SimpleViewAction<SpecLibForm>
    {
        @Override
        public ModelAndView getView(SpecLibForm form, BindException errors) throws Exception
        {
            var specLib = SpecLibInfoManager.getSpectralLibrary(form.getSpecLibId(), getContainer(), getUser());
            if (specLib == null)
            {
                errors.reject(ERROR_MSG, String.format("Could not find a spectral library with Id: %d in the folder '%s'",
                        form.getSpecLibId(), getContainer().getPath()));
                return new SimpleErrorView(errors);
            }

            ITargetedMSRun run = specLib.getRun(getUser());
            if (run == null)
            {
                errors.reject(ERROR_MSG, "Could find a Skyline document for Id: " + specLib.getRunId());
                return new SimpleErrorView(errors);
            }

            var expAnnotations = ExperimentAnnotationsManager.getExperimentIncludesContainer(getContainer());

            SpecLibInfo specLibInfo = null;
            if (form.getSpecLibInfoId() != null && expAnnotations != null)
            {
                specLibInfo = SpecLibInfoManager.get(form.getSpecLibInfoId(), expAnnotations.getContainer());
                if (specLibInfo == null)
                {
                    errors.reject(ERROR_MSG, "Could find a SpecLibInfo row for Id: " + form.getSpecLibInfoId());
                    return new SimpleErrorView(errors);
                }
            }

            VBox view = new VBox();
            view.setTitle("Library Details");
            view.addView(getLibrarySummary(form, specLib, run, specLibInfo, expAnnotations));
            view.addView(getSourceFilesView(specLib, run));
            return view;
        }

        private ModelAndView getLibrarySummary(SpecLibForm form, SpectralLibrary library, ITargetedMSRun run,
                                               @Nullable SpecLibInfo specLibInfo, @Nullable ExperimentAnnotations expAnnotations)
        {
            List<DOM.Renderable> rows = new ArrayList<>();
            rows.add(getSummaryRow("Name:", library.getName()));
            rows.add(getSummaryRow("File Name: ", SPAN(library.getFileNameHint(),
                    SPAN(at(style, "margin-left:5px; white-space: nowrap;"), library.getDownloadLink(getUser())))));
            rows.add(
                getSummaryRow("Skyline Document: ", LinkBuilder.simpleLink(run.getFileName(), PageFlowUtil.urlProvider(TargetedMSUrls.class).getShowRunUrl(run.getContainer(), run.getId())))
            );

            if (specLibInfo != null)
            {
                if (specLibInfo.getSourceType() != null)
                {
                    if (SpecLibSourceType.PUBLIC_LIBRARY == specLibInfo.getSourceType())
                    {
                        rows.add(TR(TD(cl("labkey-form-label"), "Public Library: "),
                                TD(A(at(href, specLibInfo.getSourceUrl()), specLibInfo.getSourceUrl()))));
                    }
                    else
                    {
                        rows.add(getSummaryRow("Library Source: ", specLibInfo.getSourceType().getLabel()));
                        if (specLibInfo.getSourceType() == SpecLibSourceType.OTHER_REPOSITORY)
                        {
                            rows.add(getSummaryRow("Repository Accession: ", specLibInfo.getSourceAccession()));
                        }
                    }
                }
                if (specLibInfo.getDependencyType() != null)
                {
                    rows.add(getSummaryRow("Library Dependency: ", specLibInfo.getDependencyType().getLabel()));
                }

            }

            if (form.getAllSpecLibIds() != null)
            {
                Set<Long> ids = Arrays.stream(form.getAllSpecLibIds().split(","))
                        .map(s -> NumberUtils.toLong(s, 0))
                        .filter(l -> l != 0 && library.getId() != l)
                        .collect(Collectors.toSet());
                List<SpectralLibrary> otherLibraries = SpecLibInfoManager.getLibraries(ids, getUser());
                if (!otherLibraries.isEmpty())
                {
                    List<DOM.Renderable> otherDocs = new ArrayList<>();
                    for (SpectralLibrary otherLib: otherLibraries)
                    {
                        var params = new HashMap<String, String>();
                        params.put("allSpecLibIds", form.getAllSpecLibIds());
                        if (specLibInfo != null)
                        {
                            params.put("specLibInfoId", String.valueOf(specLibInfo.getId()));
                        }
                        otherDocs.add(DIV(otherLib.getRunLibraryLink(getUser(), params)));
                    }

                    rows.add(TR(TD(cl("labkey-form-label"), String.format("Other Document%s With Library: ", otherDocs.size() > 1 ? "s" : ""),
                            TD(otherDocs))));
                }
            }

            if (expAnnotations != null)
            {
                ActionURL editSpecLibUrl = getEditSpecLibInfoURL(expAnnotations.getId(), library.getId(), form.getSpecLibInfoId(), expAnnotations.getContainer());
                ActionURL viewExperimentUrl = getViewExperimentDetailsURL(expAnnotations.getId(), expAnnotations.getContainer());
                String linkText = specLibInfo != null ? "Edit Library Details" : "Add Library Details";
                rows.add(TR(TD(at(colspan, 2), DIV(at(style, "margin-top: 10px;"),
                        new ButtonBuilder(linkText).href(editSpecLibUrl).build(),
                        HtmlString.NBSP,
                        new ButtonBuilder("Experiment Details").href(viewExperimentUrl).build()))));
            }
            HtmlView view = new HtmlView(TABLE(cl("lk-fields-table"), rows));
            view.setTitle("Summary");
            return view;
        }

        @NotNull
        private DOM.Renderable getSummaryRow(String fieldLabel, Object value)
        {
            return TR(TD(cl("labkey-form-label"), fieldLabel), TD(at(style, "padding:5px;"), value));
        }

        private ModelAndView getSourceFilesView(SpectralLibrary specLib, ITargetedMSRun run)
        {
            VBox view = new VBox();
            view.setTitle("Library Source Files");
            view.setFrame(WebPartView.FrameType.PORTAL);
            Path libPath = specLib.getLibPath(getUser());
            if (libPath == null)
            {
                view.addView(new HtmlView(DIV(errorClass(), "Library file is missing from the Skyline document")));
            }
            else
            {
                SpecLibReader reader = SpecLibReader.getReader(specLib);
                if (reader == null)
                {
                    view.addView(new HtmlView(DIV(errorClass(), "Unsupported library. Could not read library source file names.")));
                }
                else
                {
                    try
                    {
                        List<LibSourceFile> libSourceFiles = reader.readLibSourceFiles(run, specLib);
                        if (libSourceFiles == null || libSourceFiles.isEmpty())
                        {
                            view.addView(new HtmlView(DIV(errorClass(), "No library source file names were found.")));
                        }
                        else
                        {
                            List<String> spectrumFileNames = getSourceFiles(libSourceFiles, LibSourceFile::getSpectrumSourceFile);
                            List<String> idFileNames = getSourceFiles(libSourceFiles, LibSourceFile::getIdFile);
                            view.addView(new HtmlView(DIV(
                                TABLE(TR(
                                    TD(
                                        at(valign, "top", style, "padding:5px;"),
                                        createTable("Spectrum Files", spectrumFileNames)
                                    ),
                                    TD(
                                        at(valign, "top", style, "padding:5px;"),
                                        createTable("Search Results Files", idFileNames)
                                    )
                                ))
                            )));
                        }
                    }
                    catch (SpecLibReaderException e)
                    {
                        view.addView(new HtmlView(
                            DIV(DIV(
                                errorClass(),
                                "Error reading library source files."),
                                DIV(ExceptionUtil.renderException(e))
                            ))
                        );
                    }
                }
            }
            return view;
        }

        private DOM.Renderable createTable(String title, List<String> fileNames)
        {
            if (!fileNames.isEmpty())
            {
                return TABLE(at(border, 1),
                        THEAD(TR(TH(at(style, "padding:5px;"), STRONG(title)))),
                        TBODY(fileNames.stream().map(name -> TR(TD(at(style, "padding:5px;"), name)))));
            }
            return HtmlString.EMPTY_STRING;
        }

        @NotNull
        private List<String> getSourceFiles(List<LibSourceFile> libSourceFiles, Function<LibSourceFile, String> mappingFunction)
        {
            return libSourceFiles.stream().map(mappingFunction).collect(Collectors.toList()).stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Spectral Library Details");
        }
    }

    public static class SpecLibForm
    {
        private long _specLibId; // row id from targetedms.spectrumlibrary table
        private Integer _specLibInfoId; // row id from panoramapublic.speclibinfo table
        private String _allSpecLibIds; // comma separated row ids of all spectral libraries with the same attributes

        public Integer getSpecLibInfoId()
        {
            return _specLibInfoId;
        }

        public void setSpecLibInfoId(Integer specLibInfoId)
        {
            _specLibInfoId = specLibInfoId;
        }

        public long getSpecLibId()
        {
            return _specLibId;
        }

        public void setSpecLibId(long specLibId)
        {
            _specLibId = specLibId;
        }

        public String getAllSpecLibIds()
        {
            return _allSpecLibIds;
        }

        public void setAllSpecLibIds(String allSpecLibIds)
        {
            _allSpecLibIds = allSpecLibIds;
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public abstract static class AbstractMatchToUnimodAction<T extends ExperimentModInfo> extends PanoramaPublicExperimentAction<UnimodMatchForm>
    {
        private IModification _modification;

        protected abstract IModification getModification(UnimodMatchForm form, Errors errors);
        protected abstract boolean hasModInfo(UnimodMatchForm form, IModification modification, Errors errors);
        protected abstract ExperimentModificationGetter.PxModification getModificationMatch(IModification modification, UnimodModifications unimodModifications);
        protected abstract T saveModInfo(UnimodMatchForm form, UnimodModification matchedMod);
        protected abstract String getModTypeString();

        @Override
        public ModelAndView getModelAndView(UnimodMatchForm form, boolean reshow, BindException errors)
        {
            if (reshow)
            {
                errors.reject(ERROR_MSG, "An error occurred while saving the Unimod match.");
                return new SimpleErrorView(errors);
            }

            _modification = getValidModification(form, errors);
            if (_modification == null)
            {
                return getErrorsView(errors, _expAnnot, form);
            }

            UnimodModifications uMods = readUnimod(); // Read the Unimod modifications
            if (uMods == null)
            {
                return new SimpleErrorView(errors);
            }

            ExperimentModificationGetter.PxModification matchedMod;
            try
            {
                matchedMod = getModificationMatch(_modification, uMods);
            }
            catch (IllegalArgumentException e)
            {
                errors.reject(ERROR_MSG, "Error finding Unimod match. " + e.getMessage());
                return getErrorsView(errors, _expAnnot, form);
            }

            UnimodMatchBean bean = new UnimodMatchBean(form, _modification, matchedMod);
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/unimodMatchInfo.jsp", bean, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Unimod Match");
            return view;
        }

        private IModification getValidModification(UnimodMatchForm form, Errors errors)
        {
            IModification mod = getModification(form, errors);

            if (mod != null)
            {
                if (mod.getUnimodId() != null)
                {
                    errors.reject(ERROR_MSG, "Modification already has a Unimod Id");
                    return null;
                }
                if (hasModInfo(form, mod, errors)) // A Unimod match has already been saved for this modification
                {
                    return null;
                }
            }
            return mod;
        }

        @Override
        protected void validatePostCommand(UnimodMatchForm form, Errors errors)
        {
            _modification = getValidModification(form, errors);
            if (_modification == null)
            {
                return;
            }

            if (form.getUnimodId() == null)
            {
                errors.reject(ERROR_MSG, "Request does not contain a Unimod match Id.");
            }
        }

        @Override
        public boolean handlePost(UnimodMatchForm form, BindException errors) throws Exception
        {
            UnimodModifications uMods = readUnimod(); // Read the Unimod modifications
            if (uMods == null) return false;

            UnimodModification matchedMod = uMods.getById(form.getUnimodId());
            if (matchedMod == null)
            {
                errors.reject(ERROR_MSG, "Did not find a Unimod modification for the selected Unimod Id " + form.getUnimodId());
                return false;
            }

            saveModInfo(form, matchedMod);
            return true;
        }

        @Override
        public URLHelper getSuccessURL(UnimodMatchForm form)
        {
            return form.getReturnActionURL();
        }

        @Override
        public ModelAndView getSuccessView(UnimodMatchForm form) throws Exception
        {
            // If there was no return URL in the form, return this view.
            HtmlView hView = getModInfoSavedSuccessView(_modification.getName(), getModTypeString(), _expAnnot);
            hView.setFrame(WebPartView.FrameType.PORTAL);
            return hView;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Find Unimod Match");
        }
    }

    @NotNull
    private static HtmlView getErrorsView(BindException errors, ExperimentAnnotations expAnnotations, ReturnUrlForm returnUrlForm)
    {
        String buttonText = returnUrlForm.getCancelActionURL() != null ? "Back" : "Back to Experiment Details";
        ActionURL returnUrl = returnUrlForm.getCancelActionURL();
        if (returnUrl == null)
        {
            returnUrl = getViewExperimentDetailsURL(expAnnotations.getId(), expAnnotations.getContainer());
        }
        return new HtmlView(
                DIV(
                        ERRORS(errors),
                        DIV(at(style, "margin-top:20px;)"), new ButtonBuilder(buttonText).href(returnUrl))
                ));
    }

    @RequiresPermission(UpdatePermission.class)
    public static class MatchToUnimodStructuralAction extends AbstractMatchToUnimodAction<ExperimentStructuralModInfo>
    {
        @Override
        protected IModification getModification(UnimodMatchForm form, Errors errors)
        {
            var modification = TargetedMSService.get().getStructuralModification(form.getModificationId());
            if (modification == null)
            {
                errors.reject(ERROR_MSG, "Could not find a structural modification with Id " + form.getModificationId());
            }
            if (StringUtils.isBlank(modification.getFormula()))
            {
                errors.reject(ERROR_MSG, "Cannot find a Unimod match for a structural modification that does not have a formula");
                return null;
            }
            if (StringUtils.isBlank(modification.getAminoAcid()) && StringUtils.isBlank(modification.getTerminus()))
            {
                errors.reject(ERROR_MSG, "Cannot find a Unimod match for a structural modification that does not have modified amino acids or a modified terminus");
                return null;
            }
            return modification;
        }

        @Override
        protected boolean hasModInfo(UnimodMatchForm form, IModification mod, Errors errors)
        {
            var modInfo = ModificationInfoManager.getStructuralModInfo(mod.getId(), form.getId());
            if (modInfo != null)
            {
                errors.reject(ERROR_MSG, modInfo.isCombinationMod() ?
                        String.format("Structural modification Id %d (%s) is already defined as a combination of Unimod Id %d (%s) and Unimod Id %d (%s)",
                                mod.getId(), mod.getName(), modInfo.getUnimodId(), modInfo.getUnimodName(), modInfo.getUnimodId2(), modInfo.getUnimodName2()) :
                        String.format("Structural modification Id %d (%s) is already assigned the Unimod Id %d (%s).",
                                mod.getId(), mod.getName(), modInfo.getUnimodId(), modInfo.getUnimodName()));
                return true;
            }

            return false;
        }

        @Override
        protected ExperimentModificationGetter.PxModification getModificationMatch(IModification modification, UnimodModifications unimodModifications)
        {
            return ExperimentModificationGetter.getStructuralUnimodMod(modification, unimodModifications);
        }

        @Override
        protected ExperimentStructuralModInfo saveModInfo(UnimodMatchForm form, UnimodModification matchedMod)
        {
            ExperimentStructuralModInfo modInfo = new ExperimentStructuralModInfo();
            modInfo.setExperimentAnnotationsId(form.getId());
            modInfo.setModId(form.getModificationId());
            modInfo.setUnimodId(matchedMod.getId());
            modInfo.setUnimodName(matchedMod.getName());
            return ModificationInfoManager.saveStructuralModInfo(modInfo, _expAnnot, getContainer(), getUser());
        }

        @Override
        protected String getModTypeString()
        {
            return "structural";
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class MatchToUnimodIsotopeAction extends AbstractMatchToUnimodAction<ExperimentModInfo>
    {
        @Override
        protected IModification getModification(UnimodMatchForm form, Errors errors)
        {
            var modification = TargetedMSService.get().getIsotopeModification(form.getModificationId());
            if (modification == null)
            {
                errors.reject(ERROR_MSG, "Could not find an isotope modification with Id " + form.getModificationId());
            }
            if (StringUtils.isBlank(modification.getAminoAcid()))
            {
                errors.reject(ERROR_MSG, "Cannot find a Unimod match for an isotope modification that does not have modified amino acids");
                return null;
            }
            return modification;
        }

        @Override
        protected boolean hasModInfo(UnimodMatchForm form, IModification mod, Errors errors)
        {
            var modInfo = ModificationInfoManager.getIsotopeModInfo(mod.getId(), form.getId());
            if (modInfo != null)
            {
                errors.reject(ERROR_MSG, String.format("Isotope modification Id %d (%s) is already assigned the Unimod Id %d (%s).",
                        mod.getId(), mod.getName(), modInfo.getUnimodId(), modInfo.getUnimodName()));
                return true;
            }
            return false;
        }

        @Override
        protected ExperimentModificationGetter.PxModification getModificationMatch(IModification modification, UnimodModifications unimodModifications)
        {
            return ExperimentModificationGetter.getIsotopicUnimodMod((IModification.IIsotopeModification) modification, unimodModifications);
        }

        @Override
        protected ExperimentModInfo saveModInfo(UnimodMatchForm form, UnimodModification matchedMod)
        {
            var modInfo = new ExperimentIsotopeModInfo();
            modInfo.setExperimentAnnotationsId(form.getId());
            modInfo.setModId(form.getModificationId());
            modInfo.setUnimodId(matchedMod.getId());
            modInfo.setUnimodName(matchedMod.getName());
            return ModificationInfoManager.saveIsotopeModInfo(modInfo, _expAnnot, getContainer(), getUser());
        }

        @Override
        protected String getModTypeString()
        {
            return "isotope";
        }
    }

    public static class UnimodMatchBean
    {
        private final UnimodMatchForm _form;
        private final IModification _modification;
        private final ExperimentModificationGetter.PxModification _matchedMod;

        public UnimodMatchBean(UnimodMatchForm form, IModification modification, ExperimentModificationGetter.PxModification matchedMod)
        {
            _form = form;
            _modification = modification;
            _matchedMod = matchedMod;
        }

        public UnimodMatchForm getForm()
        {
            return _form;
        }

        public IModification getModification()
        {
            return _modification;
        }

        public List<UnimodModification> getUnimodMatches()
        {
            return _matchedMod.hasUnimodId() ? List.of(_matchedMod.getUnimodMatch())
                    : _matchedMod.getPossibleUnimodMatches();
        }

        public String getLabels()
        {
            String labels = "";
            if (isIsotopicMod())
            {
                var iMod = (IModification.IIsotopeModification) _modification;
                if (Boolean.TRUE.equals(iMod.getLabel13C())) labels += "13C ";
                if (Boolean.TRUE.equals(iMod.getLabel15N())) labels += "15N ";
                if (Boolean.TRUE.equals(iMod.getLabel18O())) labels += "18O ";
                if (Boolean.TRUE.equals(iMod.getLabel2H())) labels += "2H ";
            }
            return labels.trim();
        }

        public boolean isIsotopicMod()
        {
            return _modification instanceof IModification.IIsotopeModification;
        }
    }

    public static class UnimodMatchForm extends ExperimentIdForm
    {
        private long _modificationId;
        private Integer _unimodId;

        public long getModificationId()
        {
            return _modificationId;
        }

        public void setModificationId(long modificationId)
        {
            _modificationId = modificationId;
        }

        public Integer getUnimodId()
        {
            return _unimodId;
        }

        public void setUnimodId(Integer unimodId)
        {
            _unimodId = unimodId;
        }
    }

    /*
    Present two options to associate a structural modification with Unimod modifications:
    1. Find a match in Unimod for the modification's formula, modified site(s) and terminus
    2. Create a custom modification that combines two Unimod modifications
     */
    @RequiresPermission(UpdatePermission.class)
    public static class StructuralModToUnimodOptionsAction extends SimpleViewAction<UnimodMatchForm>
    {
        @Override
        public ModelAndView getView(UnimodMatchForm form, BindException errors) throws Exception
        {
            ExperimentAnnotations expAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (expAnnotations == null)
            {
                return new SimpleErrorView(errors);
            }
            var modification = TargetedMSService.get().getStructuralModification(form.getModificationId());
            if (modification == null)
            {
                errors.reject(ERROR_MSG, "Could not find a structural modification with Id " + form.getModificationId());
                return new SimpleErrorView(errors);
            }

            var findMatchUrl = new ActionURL(MatchToUnimodStructuralAction.class, getContainer())
                    .addParameter("id", form.getId())
                    .addParameter("modificationId", form.getModificationId());
            if (form.getReturnActionURL() != null)
            {
                findMatchUrl.addReturnUrl(form.getReturnActionURL());
            }
            if (form.getCancelActionURL() != null)
            {
                findMatchUrl.addCancelURL(form.getCancelActionURL());
            }

            var comboModUrl = new ActionURL(DefineCombinationModificationAction.class, getContainer())
                    .addParameter("id", form.getId())
                    .addParameter("modificationId", form.getModificationId());
            if (form.getReturnActionURL() != null)
            {
                comboModUrl.addReturnUrl(form.getReturnActionURL());
            }
            if (form.getCancelActionURL() != null)
            {
                comboModUrl.addCancelURL(form.getCancelActionURL());
            }

            var view = new HtmlView(DIV(at(style, "margin:20px;"),
                    DIV(at(style, "margin:15px;"),
                            SPAN(at(style, "margin-right: 10px;"),"Find a"),
                            SPAN(new ButtonBuilder("Unimod Match").href(findMatchUrl).build()),
                            SPAN(at(style, "margin-left: 10px;"), "for modification ", B(modification.getName()))),
                    DIV(at(style, "margin:15px;"), "OR"),
                    DIV(at(style, "margin:15px;"),
                            SPAN(at(style, "margin-right:10px;"), "Define a custom"),
                            SPAN(new ButtonBuilder("Combination Modification").href(comboModUrl).build()))));
            view.setTitle("Unimod Match Options");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Unimod Match Options for Structural Modification");
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class DefineCombinationModificationAction extends PanoramaPublicExperimentAction<CombinationModificationFrom>
    {
        private UnimodModifications _unimodModifications;
        private IModification.IStructuralModification _modification;
        private Formula _modFormula;

        @Override
        protected ModelAndView getModelAndView(CombinationModificationFrom form, boolean reshow, BindException errors)
        {
            if (!reshow)
            {
                initModifications(form, errors);
                if (errors.hasErrors())
                {
                    return getErrorsView(errors, _expAnnot, form);
                }
            }

            CombinationModificationBean bean = new CombinationModificationBean(
                    form,
                    _modification,
                    _modFormula,
                    _unimodModifications.getStructuralModifications(),
                    Arrays.stream(ChemElement.values()).map(el -> el.getSymbol()).collect(Collectors.toList())
                    );
            JspView view = new JspView<>("/org/labkey/panoramapublic/view/combinationModInfo.jsp", bean, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle("Combination Modification");
            return view;
        }

        private void initModifications(CombinationModificationFrom form, Errors errors)
        {
            _modification = TargetedMSService.get().getStructuralModification(form.getModificationId());
            if (_modification == null)
            {
                errors.reject(ERROR_MSG, "Did not find a structural modification with Id: " + form.getModificationId());
                return;
            }
            if (StringUtils.isBlank(_modification.getFormula()))
            {
                errors.reject(ERROR_MSG, "Modification '" + _modification.getName() + "' does not have a formula. " +
                        "To define a modification as a combination of two Unimod modifications it must have a formula.");
                return;
            }
            if (StringUtils.isBlank(_modification.getAminoAcid()) && StringUtils.isBlank(_modification.getTerminus()))
            {
                errors.reject(ERROR_MSG, "Modification '" + _modification.getName() + "' does not have any modified amino acids or a modified terminus. " +
                        "To define a modification as a combination of two Unimod modifications it must include the amino acid(s) or the terminus where the modification occurs.");
                return;
            }
            List<String> parseErrors = new ArrayList<>();
            _modFormula = Formula.tryParse(_modification.getFormula(), parseErrors);
            if (_modFormula == null)
            {
                // We cannot define a combination modification if the formula could not be parsed.
                errors.reject(ERROR_MSG, "Modification formula '" + _modification.getFormula() + "' could not be parsed.");
                parseErrors.forEach(err -> errors.reject(ERROR_MSG, err));
                return;
            }

            _unimodModifications = readUnimod();
        }

        @Override
        protected void validatePostCommand(CombinationModificationFrom form, Errors errors)
        {
            initModifications(form, errors);

            if (errors.hasErrors())
            {
                return;
            }

            if (form.getUnimodId1() == null || form.getUnimodId2() == null)
            {
                errors.reject(ERROR_MSG, "Please select two Unimod modifications to define a combination modification.");
                return;
            }
        }

        @Override
        public boolean handlePost(CombinationModificationFrom form, BindException errors) throws Exception
        {
            UnimodModification mod1 = _unimodModifications.getById(form.getUnimodId1());
            if (mod1 == null)
            {
                errors.reject(ERROR_MSG, "Cannot find a Unimod modification for Unimod Id: " + form.getUnimodId1());
                return false;
            }

            UnimodModification mod2 = _unimodModifications.getById(form.getUnimodId2());
            if (mod2 == null)
            {
                errors.reject(ERROR_MSG, "Cannot find a Unimod modification for Unimod Id: " + form.getUnimodId2());
                return false;
            }

            Formula combinedFormula = UnimodModification.getCombinedFormula(mod1,mod2);

            Formula diff = _modFormula.subtractFormula(combinedFormula);
            if (!diff.isEmpty())
            {
                errors.reject(ERROR_MSG, "Selected Unimod modification formulas do not add up to the formula of the modification. " +
                        "Combined formula is " + combinedFormula.getFormula() +
                        ". Difference from the modification formula is " + diff.getFormula() + ".");
                return false;
            }

            ExperimentStructuralModInfo modInfo = new ExperimentStructuralModInfo();
            modInfo.setModId(form.getModificationId());
            modInfo.setExperimentAnnotationsId(form.getId());
            modInfo.setUnimodId(mod1.getId());
            modInfo.setUnimodName(mod1.getName());
            modInfo.setUnimodId2(mod2.getId());
            modInfo.setUnimodName2(mod2.getName());
            ModificationInfoManager.saveStructuralModInfo(modInfo, _expAnnot, getContainer(), getUser());

            return true;
        }

        @Override
        public URLHelper getSuccessURL(CombinationModificationFrom form)
        {
            return form.getReturnActionURL();
        }

        @Override
        public ModelAndView getSuccessView(CombinationModificationFrom form) throws Exception
        {
            // If there was no return URL in the form, return this view.
            HtmlView hView = getModInfoSavedSuccessView(_modification.getName(), "combination", _expAnnot);
            hView.setFrame(WebPartView.FrameType.PORTAL);
            return hView;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Define Combination Modification");
        }
    }

    public static class CombinationModificationBean
    {
        private final CombinationModificationFrom _form;
        private final IModification.IStructuralModification _modification;
        private final Formula _modFormula;
        private final List<UnimodModification> _unimodModificationList;
        private final List<String> _elementOrder;

        public CombinationModificationBean(CombinationModificationFrom form, IModification.IStructuralModification modification,
                                           Formula modFormula, List<UnimodModification> unimodList, List<String> elementOrder)
        {
            _form = form;
            _modification = modification;
            _modFormula = modFormula;
            _unimodModificationList = unimodList;
            _elementOrder = elementOrder;
        }

        public CombinationModificationFrom getForm()
        {
            return _form;
        }

        public IModification.IStructuralModification getModification()
        {
            return _modification;
        }

        public Formula getModFormula()
        {
            return _modFormula;
        }

        public List<UnimodModification> getUnimodModificationList()
        {
            return _unimodModificationList;
        }

        public List<String> getElementOrder()
        {
            return _elementOrder;
        }
    }

    public static class CombinationModificationFrom extends ExperimentIdForm
    {
        private long _modificationId;
        private Integer _unimodId1;
        private String _unimodName1;
        private Integer _unimodId2;
        private String _unimodName2;

        public long getModificationId()
        {
            return _modificationId;
        }

        public void setModificationId(long modificationId)
        {
            _modificationId = modificationId;
        }

        public Integer getUnimodId1()
        {
            return _unimodId1;
        }

        public void setUnimodId1(Integer unimodId1)
        {
            _unimodId1 = unimodId1;
        }

        public String getUnimodName1()
        {
            return _unimodName1;
        }

        public void setUnimodName1(String unimodName1)
        {
            _unimodName1 = unimodName1;
        }

        public Integer getUnimodId2()
        {
            return _unimodId2;
        }

        public void setUnimodId2(Integer unimodId2)
        {
            _unimodId2 = unimodId2;
        }

        public String getUnimodName2()
        {
            return _unimodName2;
        }

        public void setUnimodName2(String unimodName2)
        {
            _unimodName2 = unimodName2;
        }
    }

    @NotNull
    private static HtmlView getModInfoSavedSuccessView(String modificationName, String modificationType, ExperimentAnnotations expAnnotations)
    {
        return getModInfoChangedSuccessView(modificationName, modificationType, "saved", expAnnotations);
    }

    @NotNull
    private static HtmlView getModInfoChangedSuccessView(String modificationName, String modificationType, String action, ExperimentAnnotations expAnnotations)
    {
        ActionURL exptModsUrl = new ActionURL(ViewExperimentModifications.class, expAnnotations.getContainer()).addParameter("id", expAnnotations.getId());
        HtmlView hView = new HtmlView(DIV(
            DIV(
                SPAN("Unimod information for " + (modificationType != null ? modificationType : "") + " modification "),
                SPAN(at(style, "font-weight:bold;"), modificationName),
                SPAN(" was successfully " + action + ".")
            ),
            BR(),
            DIV("View all the structural and isotope modifications in the experiment: ",
                new ButtonBuilder("View Experiment Modifications").href(exptModsUrl).build()),
            DIV(
                LinkBuilder.labkeyLink("[View Experiment Details]", getViewExperimentDetailsURL(expAnnotations.getId(), expAnnotations.getContainer()))
            )
        ));
        return hView;
    }

    private static UnimodModifications readUnimod()
    {
        return UnimodUtil.getUnimod();
    }

    @RequiresPermission(UpdatePermission.class)
    public static abstract class DeleteModInfoAction<T extends ExperimentModInfo> extends PanoramaPublicExperimentAction<DeleteModInfoForm>
    {
        T _modInfo;

        protected abstract T getModInfo(int modInfoId);
        protected abstract void deleteModInfo(T modInfo, ExperimentAnnotations expAnnotations);
        protected abstract IModification getModification();

        @Override
        protected ModelAndView getModelAndView(DeleteModInfoForm form, boolean reshow, BindException errors)
        {
            if (errors.hasErrors())
            {
                return new SimpleErrorView(errors);
            }
            errors.reject(ERROR_MSG, "Action does not support GET requests");
            return new SimpleErrorView(errors);
        }

        @Override
        protected void validatePostCommand(DeleteModInfoForm form, Errors errors) {}

        @Override
        public boolean handlePost(DeleteModInfoForm form, BindException errors) throws Exception
        {
            _modInfo = getModInfo(form.getModInfoId());
            if (_modInfo == null)
            {
                errors.reject(ERROR_MSG, "Could not find saved modification information for Id " + form.getModInfoId());
                return false;
            }
            if (_modInfo.getExperimentAnnotationsId() != form.getId())
            {
                // It is enough to check that the experimentAnnotationsId in the form matches the id saved with the mod info.
                // The container check on the ExperimentAnnotations has already happened in the super class - PanoramaPublicExperimentAction.validateCommand()
                errors.reject(ERROR_MSG, String.format("Modification information with Id %d does not belong to experiment Id %d ",
                        form.getModInfoId(), form.getId()));
                return false;
            }

            deleteModInfo(_modInfo, _expAnnot);

            return true;
        }

        @Override
        public URLHelper getSuccessURL(DeleteModInfoForm form)
        {
            return form.getReturnActionURL();
        }

        @Override
        public ModelAndView getSuccessView(DeleteModInfoForm form) throws Exception
        {
            // If there was no return URL in the form, return this view.
            IModification mod = getModification();
            HtmlView hView = getModInfoChangedSuccessView(mod != null ? mod.getName() : "", null, "deleted", _expAnnot);
            hView.setFrame(WebPartView.FrameType.PORTAL);
            return hView;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Delete Modification Information");
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class DeleteStructuralModInfoAction extends DeleteModInfoAction<ExperimentStructuralModInfo>
    {
        @Override
        protected ExperimentStructuralModInfo getModInfo(int modInfoId)
        {
            return ModificationInfoManager.getStructuralModInfo(modInfoId);
        }

        @Override
        protected void deleteModInfo(ExperimentStructuralModInfo modInfo, ExperimentAnnotations expAnnotations)
        {
            ModificationInfoManager.deleteStructuralModInfo(modInfo, expAnnotations, getContainer(), getUser());
        }

        @Override
        protected IModification getModification()
        {
            return TargetedMSService.get().getStructuralModification(_modInfo.getModId());
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class DeleteIsotopeModInfoAction extends DeleteModInfoAction<ExperimentIsotopeModInfo>
    {
        @Override
        protected ExperimentIsotopeModInfo getModInfo(int modInfoId)
        {
            return ModificationInfoManager.getIsotopeModInfo(modInfoId);
        }

        @Override
        protected void deleteModInfo(ExperimentIsotopeModInfo modInfo, ExperimentAnnotations expAnnotations)
        {
            ModificationInfoManager.deleteIsotopeModInfo(modInfo, expAnnotations, getContainer(), getUser());
        }

        @Override
        protected IModification getModification()
        {
            return TargetedMSService.get().getIsotopeModification(_modInfo.getModId());
        }
    }

    public static class DeleteModInfoForm extends ExperimentIdForm
    {
        private int _modInfoId;

        public int getModInfoId()
        {
            return _modInfoId;
        }

        public void setModInfoId(int modInfoId)
        {
            _modInfoId = modInfoId;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class ViewExperimentModifications extends SimpleViewAction<ExperimentIdForm>
    {
        @Override
        public ModelAndView getView(final ExperimentIdForm form, BindException errors)
        {
            ExperimentAnnotations exptAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (exptAnnotations == null)
            {
                return new SimpleErrorView(errors, true);
            }

            TargetedMSService svc = TargetedMSService.get();
            List<ITargetedMSRun> runs = ExperimentAnnotationsManager.getTargetedMSRuns(exptAnnotations);

            VBox result = new VBox();

            result.addView(new HtmlView(DIV(at(style, "margin: 10px 0 20px 0;"),
                    new ButtonBuilder("View Experiment Details").href(getViewExperimentDetailsURL(exptAnnotations.getId(), getContainer())).build()))
            );

            if (hasStructuralMods(svc, runs))
            {
                result.addView(new HtmlView(H3(at(style, "margin-top:10px;"),"Structural Modifications")));
                if (!ModificationInfoManager.getStructuralModInfosForExperiment(exptAnnotations.getId(), getContainer()).isEmpty())
                {
                    result.addView(getAssignedUnimodMatchesMessage());
                }
                QueryView strModsView = new ModificationsView.StructuralModsView(getViewContext(), exptAnnotations);
                strModsView.setFrame(WebPartView.FrameType.NONE);
                result.addView(strModsView);
            }
            else
            {
                result.addView(new HtmlView(DIV(at(style, "margin:10px;"),EM("Skyline documents in the experiment do not have any structural modifications"))));
            }

            if (hasIsotopeMods(svc, runs))
            {
                result.addView(new HtmlView(H3(at(style, "margin-top:10px;"),"Isotope Modifications")));
                if (!ModificationInfoManager.getIsotopeModInfosForExperiment(exptAnnotations.getId(), getContainer()).isEmpty())
                {
                    result.addView(getAssignedUnimodMatchesMessage());
                }
                QueryView isotopeModsView = new ModificationsView.IsotopeModsView(getViewContext(), exptAnnotations);
                 isotopeModsView.setFrame(WebPartView.FrameType.NONE);
                result.addView(isotopeModsView);
            }
            else
            {
                result.addView(new HtmlView(DIV(at(style, "margin:10px;"),EM("Skyline documents in the experiment do not have any isotope modifications"))));
            }
            result.setFrame(WebPartView.FrameType.PORTAL);
            return result;
        }

        private HtmlView getAssignedUnimodMatchesMessage()
        {
            return new HtmlView(DIV(errorClass(),
                    EM("Unimod Ids starting with ", STRONG("**"), " in the Unimod Match column were assigned based on the formula, "
                            + "modification site(s) and terminus in the modification definition.")));
        }
        private boolean hasStructuralMods(TargetedMSService svc, List<ITargetedMSRun> runs)
        {
            return runs.stream().anyMatch(run -> !svc.getStructuralModificationsUsedInRun(run.getId()).isEmpty());
        }

        private boolean hasIsotopeMods(TargetedMSService svc, List<ITargetedMSRun> runs)
        {
            return runs.stream().anyMatch(run -> !svc.getIsotopeModificationsUsedInRun(run.getId()).isEmpty());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Experiment Modifications");
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public abstract static class UploadMissingFilesAction extends SimpleViewAction<ExperimentIdForm>
    {
        abstract @Nullable Status getValidationStatus(DataValidation validation, BindException errors);
        abstract @NotNull String getMissingFilesMessage();
        abstract @NotNull String getViewTitle();

        @Override
        public ModelAndView getView(ExperimentIdForm form, BindException errors) throws Exception
        {
            ExperimentAnnotations expAnnotations = form.lookupExperiment();
            if (expAnnotations == null)
            {
                errors.reject(ERROR_MSG, "No experiment found for Id " + form.getId());
                return new SimpleErrorView(errors);
            }

            if (!expAnnotations.getContainer().equals(getContainer()))
            {
                // The user may be uploading files in a sub-folder of the experiment
                ExperimentAnnotations experimentForSubfolder = ExperimentAnnotationsManager.getExperimentIncludesContainer(getContainer());
                if (experimentForSubfolder == null || experimentForSubfolder.getId() != expAnnotations.getId())
                {
                    errors.reject(ERROR_MSG, String.format("Experiment with Id %d does not include folder '%s'.", expAnnotations.getId(), getContainer().getPath()));
                    return new SimpleErrorView(errors);
                }
            }

            DataValidation validation = DataValidationManager.getLatestValidation(expAnnotations.getId(), expAnnotations.getContainer());
            if (validation == null)
            {
                errors.reject(ERROR_MSG, "Could not find the latest validation row for experiment Id " + expAnnotations.getId());
                return new SimpleErrorView(errors);
            }
            Status validationStatus = getValidationStatus(validation, errors);
            if (validationStatus == null)
            {
                return getErrorsView(errors, expAnnotations, form);
            }

            HtmlView htmlView = new HtmlView(DIV(at(style, "margin: 15px 0 15px 0;"),
                    "Please upload the missing files in the files browser below. ",
                    getMissingFilesMessage(),
                    DIV(at(style, "margin: 0px 0 0 0;"), "Click the button to rerun validation after all the files have been uploaded."),
                    DIV(at(style, "margin:15px;"),
                            getRerunDataValidationButton(expAnnotations, expAnnotations.getContainer()),
                            SPAN(at(style, "margin:10x;"), HtmlString.NBSP),
                            new ButtonBuilder("Cancel").href(form.getReturnActionURL(getViewExperimentDetailsURL(expAnnotations.getId(), expAnnotations.getContainer()))))));

            VBox view = new VBox();
            String fileRootString = FileContentService.FILES_LINK + "/" + RAW_FILES_DIR + "/";
            FilesWebPart fwp = new FilesWebPart(getContainer(), null, fileRootString);
            fwp.setFrame(WebPartView.FrameType.NONE);
            fwp.setShowTitle(false);

            view.addView(htmlView);
            view.addView(fwp);
            view.addView(new JspView<>("/org/labkey/panoramapublic/view/publish/pxMissingFiles.jsp",
                                new PxValidationStatusBean(expAnnotations, null, null, validationStatus)));
            view.setTitle(getViewTitle());
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Upload Files");
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class UploadSampleFilesAction extends UploadMissingFilesAction
    {
        @Override
        @Nullable Status getValidationStatus(DataValidation validation, BindException errors)
        {
            Status validationStatus = DataValidationManager.getIncompleteSkyDocsInContainer(validation, getContainer(), getUser());
            if (validationStatus.getSkylineDocs().isEmpty())
            {
                errors.reject(ERROR_MSG, "Could not find Skyline documents in the folder with missing sample files.");
                return null;
            }
            return validationStatus;
        }

        @Override
        @NotNull String getMissingFilesMessage()
        {
            return "The table below the files browser lists all the Skyline documents in this folder with missing sample files.";
        }

        @Override
        @NotNull String getViewTitle()
        {
            return "Upload Missing Sample Files";
        }
    }

    @RequiresPermission(UpdatePermission.class)
    public static class UploadSpecLibSourceFilesAction extends UploadMissingFilesAction
    {
        @Override
        @Nullable Status getValidationStatus(DataValidation validation, BindException errors)
        {
            Status validationStatus = DataValidationManager.getIncompleteSpecLibs(validation, getUser());
            if (validationStatus.getSpectralLibraries().isEmpty())
            {
                errors.reject(ERROR_MSG, "Could not find spectral libraries in the experiment with missing source files.");
                return null;
            }
            return validationStatus;
        }

        @Override
        @NotNull String getMissingFilesMessage()
        {
            return "The table below the files browser lists all the spectral libraries with missing source files.";
        }

        @Override
        @NotNull String getViewTitle()
        {
            return "Upload Missing Spectral Library Source Files";
        }
    }

    public static abstract class AbstractCatalogEntryAction extends FormViewAction<CatalogEntryForm>
    {
        private ExperimentAnnotations _expAnnot;

        abstract CatalogEntryBean getViewBean(CatalogEntryForm form, ExperimentAnnotations expAnnotations, boolean reshow, BindException errors);
        abstract String getFormTitle();
        abstract CatalogEntry getCatalogEntry(ExperimentAnnotations expAnnotations, String description, @Nullable String imageFileName, Errors errors);
        abstract AttachmentFile getValidatedImageFile(CatalogEntryForm form, CatalogEntrySettings settings, Errors errors);
        abstract void saveEntry(CatalogEntry entry, AttachmentFile imageFile, ExperimentAnnotations expAnnotations) throws IOException;
        abstract void sendNotification(ExperimentAnnotations expAnnotations);

        @Override
        public ModelAndView getView(CatalogEntryForm form, boolean reshow, BindException errors)
        {
            ExperimentAnnotations expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors); // container check
            if (expAnnot == null)
            {
                return new SimpleErrorView(errors);
            }

            // We expect this action to be invoked in the Panorama Public copy of an experiment, so there should be a shortUrl.
            if (expAnnot.getShortUrl() == null)
            {
                errors.reject(ERROR_MSG, "Experiment does not have a permanent link. Catalog entry cannot be added.");
                return new SimpleErrorView(errors);
            }

            CatalogEntryBean bean = getViewBean(form, expAnnot, reshow, errors);
            if (!reshow && errors.hasErrors())
            {
                return new SimpleErrorView(errors);
            }

            JspView<CatalogEntryBean> view = new JspView<>("/org/labkey/panoramapublic/view/publish/catalogEntryForm.jsp", bean, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            view.setTitle(getFormTitle());
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Panorama Public Catalog Entry");
        }

        @Override
        public void validateCommand(CatalogEntryForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(CatalogEntryForm form, BindException errors)
        {
            _expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors); // container check
            if(_expAnnot == null)
            {
                return false;
            }

            CatalogEntrySettings settings = CatalogEntryManager.getCatalogEntrySettings();
            if(StringUtils.isBlank(form.getDatasetDescription()))
            {
                errors.reject(ERROR_MSG, "Please enter a short description");
            }
            else
            {
                if (form.getDatasetDescription().length() > settings.getMaxTextChars())
                {
                    errors.reject(ERROR_MSG, "Description must be " + settings.getMaxTextChars() + " characters or less");
                }
            }

            AttachmentFile imageFile = getValidatedImageFile(form, settings, errors);
            CatalogEntry entry = getCatalogEntry(_expAnnot, form.getDatasetDescription(),
                    imageFile != null ? form.getImageFileName() : null, errors);

            if (errors.hasErrors())
            {
                return false;
            }

            try
            {
                saveEntry(entry, imageFile, _expAnnot);
            }
            catch (IOException e)
            {
                errors.reject(ERROR_MSG,"Unable to save image file. Error was: " + e.getMessage());
                return false;
            }

            sendNotification(_expAnnot);

            return true;
        }

        @Nullable AttachmentFile getValidatedImageFile(CatalogEntryForm form, CatalogEntrySettings settings, boolean required, Errors errors)
        {
            boolean imageUploaded = !StringUtils.isBlank(form.getImageFile());
            if (required && !imageUploaded)
            {
                errors.reject(ERROR_MSG, "Please upload an image file");
                return null;
            }
            if (!imageUploaded)
            {
                return null;
            }
            String imageString = form.getImageFile();

            // HTMLCanvasElement.toDataURL("image/png") returns a data URL containing a base64 encoded representation of
            // the image in image/png format. The data URL is prefixed with data:image/png;base64,
            // HTMLCanvasElement.toDataURL(): https://developer.mozilla.org/en-US/docs/Web/API/HTMLCanvasElement/toDataURL
            // Data URLs: https://developer.mozilla.org/en-US/docs/Web/HTTP/Basics_of_HTTP/Data_URLs
            String prefix = "data:image/png;base64,";

            if (!imageString.startsWith(prefix))
            {
                errors.reject(ERROR_MSG, "Attached file does not appear to be an image");
                return null;
            }

            imageString = imageString.substring(prefix.length());
            byte[] decodedBytes = Base64.getDecoder().decode(imageString);

            long maxSize = Math.min(settings.getMaxFileSize(), AppProps.getInstance().getMaxBLOBSize());
            if (decodedBytes.length > maxSize)
            {

                errors.reject(ERROR_MSG, "File size cannot be more than " + FileUtils.byteCountToDisplaySize(maxSize));
                return null;
            }

            return new ByteArrayAttachmentFile(form.getImageFileName(), decodedBytes, "image/png");
        }

        @Override
        public URLHelper getSuccessURL(CatalogEntryForm form)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(CatalogEntryForm form)
        {
            ButtonBuilder.Button backBtn;
            if (form.getReturnActionURL() != null)
            {
                backBtn = new ButtonBuilder("Back").href(form.getReturnActionURL()).build();
            }
            else
            {
                backBtn = new ButtonBuilder("Back to folder")
                                .href(PageFlowUtil.urlProvider(ProjectUrls.class)
                                .getBeginURL(_expAnnot.getContainer())).build();
            }
            ButtonBuilder.Button viewEntryButton = null;
            CatalogEntry entry = CatalogEntryManager.getEntryForExperiment(_expAnnot);
            if (entry != null)
            {
                ActionURL url = PanoramaPublicController.getViewCatalogEntryUrl(_expAnnot, entry);
                viewEntryButton = new ButtonBuilder("View Entry").href(url).build();
            }
            return new HtmlView(
                    DIV("Thank you for submitting your entry for the Panorama Public data catalog. " +
                                    "Your entry will be reviewed by an administrator and included in the slideshow " +
                                    "on " + AppProps.getInstance().getBaseServerUrl(),
                            DIV(at(style, "margin-top:10px"),
                                    viewEntryButton != null ? SPAN(at(style, "margin-right:10px;"), viewEntryButton) : HtmlString.EMPTY_STRING,
                                    SPAN(backBtn))));
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class AddCatalogEntryAction extends AbstractCatalogEntryAction
    {
        @Override
        CatalogEntryBean getViewBean(CatalogEntryForm form, ExperimentAnnotations expAnnotations, boolean reshow, BindException errors)
        {
            return new CatalogEntryBean(form, expAnnotations, null);
        }

        @Override
        public String getFormTitle()
        {
            return "Add Catalog Entry";
        }

        @Override
        AttachmentFile getValidatedImageFile(CatalogEntryForm form, CatalogEntrySettings settings, Errors errors)
        {
            return getValidatedImageFile(form, settings,
                    true, // We are adding a new entry. An image file is required.
                    errors);
        }

        @Override
        CatalogEntry getCatalogEntry(ExperimentAnnotations expAnnotations, String description, String imageFileName, Errors errors)
        {
            if (CatalogEntryManager.getEntryForExperiment(expAnnotations) != null)
            {
                errors.reject(ERROR_MSG, "A catalog entry already exists for the Panorama Public URL: "
                        + expAnnotations.getShortUrl().renderShortURL());
                return null;
            }
            CatalogEntry entry = new CatalogEntry();
            entry.setDescription(description);
            entry.setImageFileName(imageFileName);
            entry.setShortUrl(expAnnotations.getShortUrl());
            return entry;
        }

        @Override
        void saveEntry(CatalogEntry entry, AttachmentFile imageFile, ExperimentAnnotations expAnnotations) throws IOException
        {
            CatalogEntryManager.saveEntry(entry, imageFile, expAnnotations, getUser());
        }

        @Override
        void sendNotification(ExperimentAnnotations expAnnotations)
        {
            // Post a message that a catalog entry has been added.
            JournalSubmission submission = SubmissionManager.getSubmissionForJournalCopy(expAnnotations);
            Journal journal = JournalManager.getJournal(submission.getJournalId());
            PanoramaPublicNotification.notifyCatalogEntryAdded(expAnnotations, journal, submission.getJournalExperiment(), getUser());
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class EditCatalogEntryAction extends AbstractCatalogEntryAction
    {
        @Override
        CatalogEntryBean getViewBean(CatalogEntryForm form, ExperimentAnnotations expAnnotations, boolean reshow, BindException errors)
        {
            CatalogEntry entry = getCatalogEntry(expAnnotations, errors);
            if (entry != null && !reshow)
            {
                form.setDatasetDescription(entry.getDescription());
                form.setImageFileName(entry.getImageFileName());
            }
            return new CatalogEntryBean(form, expAnnotations, entry);
        }

        @Nullable
        private CatalogEntry getCatalogEntry(ExperimentAnnotations expAnnotations, Errors errors)
        {
            CatalogEntry entry = CatalogEntryManager.getEntryForExperiment(expAnnotations);
            if (entry == null)
            {
                errors.reject(ERROR_MSG,"Could not find an existing catalog entry for Panorama Public URL: "
                        + expAnnotations.getShortUrl().renderShortURL());
            }
            return entry;
        }

        @Override
        public String getFormTitle()
        {
            return "Edit Catalog Entry";
        }

        @Override
        AttachmentFile getValidatedImageFile(CatalogEntryForm form, CatalogEntrySettings settings, Errors errors)
        {
            return getValidatedImageFile(form, settings,
                    false, // We are editing an existing entry. The user is not required to upload a new image file.
                    errors);
        }

        @Override
        CatalogEntry getCatalogEntry(ExperimentAnnotations expAnnotations, String description, String imageFileName, Errors errors)
        {
            CatalogEntry entry = getCatalogEntry(expAnnotations, errors);
            if (entry != null)
            {
                entry.setApproved(null);
                entry.setDescription(description);
                if (imageFileName != null)
                {
                    entry.setImageFileName(imageFileName);
                }
            }
            return entry;
        }

        @Override
        void saveEntry(CatalogEntry entry, AttachmentFile imageFile, ExperimentAnnotations expAnnotations) throws IOException
        {
            CatalogEntryManager.updateEntry(entry, expAnnotations, imageFile, getUser());
        }

        @Override
        void sendNotification(ExperimentAnnotations expAnnotations)
        {
            // Don't post a message if the catalog entry is edited.
        }
    }

    public static class CatalogEntryBean
    {
        private final CatalogEntryForm _form;
        private final Attachment _imageAttachment;
        private final ExperimentAnnotations _experimentAnnotations;

        public CatalogEntryBean(CatalogEntryForm form, ExperimentAnnotations experimentAnnotations, CatalogEntry catalogEntry)
        {
            _form = form;
            _experimentAnnotations = experimentAnnotations;
            _imageAttachment = catalogEntry != null ? catalogEntry.getAttachment() : null;
        }

        public CatalogEntryForm getForm()
        {
            return _form;
        }

        public String getImageFileName()
        {
            return _imageAttachment != null ? _imageAttachment.getName() : null;
        }

        public String getImageUrlEncoded()
        {
            if (_imageAttachment != null)
            {
                return getCatalogImageDownloadUrl(_experimentAnnotations, _imageAttachment.getName()).getLocalURIString();
            }
            return null;
        }
    }

    public static class CatalogEntryForm extends ExperimentIdForm
    {
        private String _datasetDescription;
        private String _imageFile;
        private String _imageFileName;

        public String getDatasetDescription()
        {
            return _datasetDescription;
        }

        public void setDatasetDescription(String datasetDescription)
        {
            _datasetDescription = datasetDescription;
        }

        public String getImageFile()
        {
            return _imageFile;
        }

        public void setImageFile(String imageFile)
        {
            _imageFile = imageFile;
        }

        public String getImageFileName()
        {
            return _imageFileName;
        }

        public void setImageFileName(String imageFileName)
        {
            _imageFileName = imageFileName;
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class ViewCatalogEntryAction extends SimpleViewAction<IdForm>
    {
        @Override
        public ModelAndView getView(IdForm form, BindException errors)
        {
            CatalogEntry entry = CatalogEntryManager.get(form.getId());
            if (entry == null)
            {
                errors.reject(ERROR_MSG,"Could not find a catalog entry for Id: " + form.getId());
                return new SimpleErrorView(errors);
            }

            ExperimentAnnotations expAnnotations = ExperimentAnnotationsManager.getExperimentForShortUrl(entry.getShortUrl());
            if (expAnnotations == null)
            {
                errors.reject(ERROR_MSG, "Could not find an experiment for catalog entry Id " + form.getId()
                        + " and URL " + entry.getShortUrl().renderShortURL());
                return new SimpleErrorView(errors);
            }

            ensureCorrectContainer(getContainer(), expAnnotations.getContainer(), getViewContext()); // container check

            return new CatalogEntryWebPart(expAnnotations, getUser(), form.getReturnActionURL(PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(getContainer())));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Panorama Public Catalog Entry");
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class DeleteCatalogEntryAction extends FormHandlerAction<ExperimentIdForm>
    {
        @Override
        public void validateCommand(ExperimentIdForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(ExperimentIdForm form, BindException errors)
        {
            ExperimentAnnotations expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors); // container check
            if(expAnnot == null)
            {
                return false;
            }
            CatalogEntry entry = CatalogEntryManager.getEntryForExperiment(expAnnot);
            if (entry == null)
            {
                errors.reject(ERROR_MSG, "Could not find a catalog entry for experiment Id " + form.getId());
                return false;
            }
            CatalogEntryManager.deleteEntryForExperiment(entry, expAnnot, getUser());
            return true;
        }

        @Override
        public ActionURL getSuccessURL(ExperimentIdForm form)
        {
            return form.getReturnActionURL(getViewExperimentDetailsURL(form.getId(), getContainer()));
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ChangeCatalogEntryStateAction extends FormHandlerAction<ChangeCatalogEntryStateForm>
    {
        @Override
        public void validateCommand(ChangeCatalogEntryStateForm form, Errors errors)
        {
        }

        @Override
        public boolean handlePost(ChangeCatalogEntryStateForm form, BindException errors)
        {
            ExperimentAnnotations expAnnot = getValidExperiment(form, getContainer(), getViewContext(), errors); // container check
            if(expAnnot == null)
            {
                return false;
            }
            CatalogEntry entry = CatalogEntryManager.getEntryForExperiment(expAnnot);
            if (entry == null)
            {
                errors.reject(ERROR_MSG, "Could not find a catalog entry for experiment Id " + form.getId());
                return false;
            }
            if (entry.getId() != form.getCatalogEntryId())
            {
                errors.reject(ERROR_MSG, "Catalog entry Id for experiment Id " + form.getId()
                        + " does not match the catalog entry Id in the form (" + form.getCatalogEntryId() + ")");
                return false;
            }
            entry.setApproved(form.getApprove());
            CatalogEntryManager.update(entry, getUser());
            return true;
        }

        @Override
        public ActionURL getSuccessURL(ChangeCatalogEntryStateForm form)
        {
            return form.getReturnActionURL(getViewExperimentDetailsURL(form.getId(), getContainer()));
        }
    }

    public static class ChangeCatalogEntryStateForm extends ExperimentIdForm
    {
        private Integer _catalogEntryId;
        private Boolean approve;

        public Integer getCatalogEntryId()
        {
            return _catalogEntryId;
        }

        public void setCatalogEntryId(Integer catalogEntryId)
        {
            _catalogEntryId = catalogEntryId;
        }

        public Boolean getApprove()
        {
            return approve;
        }

        public void setApprove(Boolean approved)
        {
            this.approve = approved;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class CatalogImageDownloadAction extends BaseDownloadAction<AttachmentForm>
    {
        @Nullable
        @Override
        public Pair<AttachmentParent, String> getAttachment(AttachmentForm form)
        {
            ExperimentAnnotations expAnnot = ExperimentAnnotationsManager.getExperimentInContainer(getContainer());
            if (expAnnot == null)
            {
                throw new NotFoundException("Could not find an experiment in the folder");
            }

            if (!expAnnot.getContainer().hasPermission(getUser(), ReadPermission.class))
            {
                throw new UnauthorizedException();
            }

            ShortURLRecord shortUrl = expAnnot.getShortUrl();
            if (shortUrl != null && Objects.equals(form.getEntityId(), shortUrl.getEntityId().toString()))
            {
                return new Pair<>(new CatalogImageAttachmentParent(shortUrl, expAnnot.getContainer()), form.getName());
            }
            return null;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class VerifySymlinksAction extends ReadOnlyApiAction<CatalogForm>
    {
        @Override
        public Object execute(CatalogForm catalogForm, BindException errors) throws Exception
        {
            if (PanoramaPublicSymlinkManager.get().verifySymlinks())
                return success();

            errors.reject(ERROR_MSG, "Problems with symlink registration. See log for details.");
            return null;
        }
    }

    @RequiresPermission(ReadPermission.class)
    public static class GetCatalogApiAction extends ReadOnlyApiAction<CatalogForm>
    {
        @Override
        public Object execute(CatalogForm form, BindException errors) throws Exception
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            List<JSONObject> jsonEntryList = new ArrayList<>();

            int maxEntries = form.getMaxEntries() != null ? form.getMaxEntries()
                    : CatalogEntryManager.getCatalogEntrySettings().getMaxDisplayEntries();

            List<CatalogEntry> entryList = CatalogEntryManager.getEntries(form.getCatalogEntryType(), maxEntries);
            for (CatalogEntry entry : entryList)
            {
                ExperimentAnnotations expAnnotations = ExperimentAnnotationsManager.getExperimentForShortUrl(entry.getShortUrl());
                if (expAnnotations != null)
                {
                    JSONObject jsonObject = new JSONObject();
                    jsonObject.put("title", expAnnotations.getTitle());
                    jsonObject.put("description", entry.getDescription());
                    jsonObject.put("imageUrl", PanoramaPublicController.getCatalogImageDownloadUrl(expAnnotations, entry.getImageFileName()).getLocalURIString());
                    jsonObject.put("accessUrl", entry.getShortUrl().renderShortURL());
                    jsonEntryList.add(jsonObject);
                }
            }
            response.put("catalog", jsonEntryList);
            return response;
        }
    }

    public static class CatalogForm
    {
        private Integer _maxEntries;
        private String _entryType;

        public Integer getMaxEntries()
        {
            return _maxEntries;
        }

        public void setMaxEntries(Integer maxEntries)
        {
            _maxEntries = maxEntries;
        }

        public String getEntryType()
        {
            return _entryType;
        }

        public void setEntryType(String entryType)
        {
            _entryType = entryType;
        }

        public CatalogEntryType getCatalogEntryType()
        {
            return EnumUtils.getEnum(CatalogEntryType.class, _entryType, CatalogEntryType.Approved);
        }
    }


    @RequiresPermission(ReadPermission.class)
    public static class ViewSlideshowAction extends SimpleViewAction
    {
        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Panorama Public Slideshow");
        }

        @Override
        public ModelAndView getView(Object o, BindException errors)
        {
            JspView<Object> view = new JspView<>("/org/labkey/panoramapublic/view/viewSlideshow.jsp", null, errors);
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }
    }

    @RequiresPermission(ReadPermission.class)
    @RequiresLogin
    public static class MyDataViewAction extends SimpleViewAction<Object>
    {
        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("My Panorama Public Data");
        }

        @Override
        public ModelAndView getView(Object o, BindException errors) throws Exception
        {
            QuerySettings settings = new QuerySettings(getViewContext(),  MyDataTableInfo.NAME, MyDataTableInfo.NAME);
            settings.setContainerFilterName(ContainerFilter.Type.CurrentAndSubfolders.name());
            QueryView view = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), settings, errors);
            view.setTitle("Panorama Public Experiments");
            view.setShowRecordSelectors(false);
            view.setShowExportButtons(false);
            view.setShowDetailsColumn(false);
            view.setShowDeleteButton(false);
            view.setShowUpdateColumn(false);
            view.setShowInsertNewButton(false);
            view.disableContainerFilterSelection();
            return view;
        }
    }

    @RequiresSiteAdmin
    public static class CreatePanoramaPublicMessageAction extends SimpleViewAction<PanoramaPublicMessageForm>
    {
        @Override
        public ModelAndView getView(PanoramaPublicMessageForm form, BindException errors) throws Exception
        {
            QuerySettings qSettings = new QuerySettings(getViewContext(),  PanoramaPublicSchema.TABLE_EXPERIMENT_ANNOTATIONS,
                    PanoramaPublicSchema.TABLE_EXPERIMENT_ANNOTATIONS);
            qSettings.setContainerFilterName(ContainerFilter.Type.CurrentAndSubfolders.name());
            QueryView tableView = new QueryView(new PanoramaPublicSchema(getUser(), getContainer()), qSettings, errors);
            tableView.setTitle("Panorama Public Experiments");

            form.setDataRegionName(tableView.getDataRegionName());

            JspView<PanoramaPublicMessageForm> jspView = new JspView<>("/org/labkey/panoramapublic/view/createMessageForm.jsp", form, errors);
            return new VBox(jspView, tableView);
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Message for Panorama Public Submitters");
        }
    }

    @RequiresSiteAdmin
    public class PostPanoramaPublicMessageAction extends ConfirmAction<PanoramaPublicMessageForm>
    {
        @Override
        public void validateCommand(PanoramaPublicMessageForm form, Errors errors)
        {
            List<Integer> selectedExperimentIds = form.getSelectedExperimentIds();
            if (selectedExperimentIds.isEmpty())
            {
                errors.reject(ERROR_MSG, "Please select at least one experiment");
            }
            if (StringUtils.isEmpty(form.getMessageTitle()))
            {
                errors.reject(ERROR_MSG, "Please enter a prefix for the message title");
            }
            if (StringUtils.isEmpty(form.getMessage()))
            {
                errors.reject(ERROR_MSG, "Please enter a message");
            }
            else
            {
                List<String> validationErrors = new ArrayList<>();

                HtmlString formattedMessage = WikiRenderingService.get().getFormattedHtml(WikiRendererType.MARKDOWN, form.getMessage(), null);
                PageFlowUtil.validateHtml(formattedMessage.renderToString(), validationErrors, false);
                if (!validationErrors.isEmpty())
                {
                    errors.reject(ERROR_MSG, "Message could not be validated due to the following errors:");
                    for (String err : validationErrors)
                    {
                        errors.reject(ERROR_MSG, err);
                    }
                }
            }
        }

        @Override
        public ModelAndView getConfirmView(PanoramaPublicMessageForm form, BindException errors)
        {
            List<Integer> selectedExperimentIds = form.getSelectedExperimentIds();
            List<ExperimentAnnotations> experiments = new ArrayList<>();
            for (Integer selectedId: selectedExperimentIds)
            {
                experiments.add(ExperimentAnnotationsManager.get(selectedId));
            }
            form.setExperiments(experiments);

            MessageExampleBean exampleBean = createExampleMessage(selectedExperimentIds, form, errors);
            if (exampleBean == null)
            {
                errors.reject(ERROR_MSG, "Could not create an example message from the selected experiment Ids");
                return new SimpleErrorView(errors, true);
            }

            return new JspView<>("/org/labkey/panoramapublic/view/confirmPostMessage.jsp", exampleBean, errors);
        }

        private MessageExampleBean createExampleMessage(List<Integer> experimentIds, PanoramaPublicMessageForm form, BindException errors)
        {
            Journal journal = JournalManager.getJournal(JournalManager.PANORAMA_PUBLIC);
            Container announcementsContainer = journal.getSupportContainer();
            AnnouncementService announcementSvc = AnnouncementService.get();

            for (Integer experimentId: experimentIds)
            {
                ExperimentAnnotations expAnnotations = ExperimentAnnotationsManager.get(experimentId);
                JournalSubmission submission = SubmissionManager.getSubmissionForExperiment(expAnnotations);
                if (submission == null || submission.getLatestSubmission() == null)
                {
                    continue;
                }
                Announcement announcement = submission.getAnnouncement(announcementSvc, announcementsContainer, getUser());
                if (announcement == null)
                {
                    continue; // old data before we started posting submission requests to a message board
                }

                String title = !StringUtils.isBlank(form.getMessageTitle()) ? StringUtils.trim(form.getMessageTitle()) + " " + expAnnotations.getShortUrl().renderShortURL() : announcement.getTitle();
                String message = PanoramaPublicNotification.replaceLinkPlaceholders(form.getMessage(), expAnnotations, announcement, announcementsContainer);
                StringBuilder messageBody = PanoramaPublicNotification.getFullMessageBody(message, expAnnotations.getSubmitterUser(), getUser());
                if (messageBody.toString().contains(PanoramaPublicNotification.PLACEHOLDER))
                {
                    errors.reject(ERROR_MSG, "Some placeholders were not substituted");
                }
                MessageExampleBean example = new MessageExampleBean();
                example.setForm(form);
                example.setExperimentAnnotations(expAnnotations);
                example.setTitle(title);
                example.setMessage(messageBody.toString());
                example.setMarkdownMessage(WikiRenderingService.get().getFormattedHtml(WikiRendererType.MARKDOWN, messageBody.toString(), "Panorama experiment " + experimentId));
                return example;
            }
            return null;
        }

        @Override
        public boolean handlePost(PanoramaPublicMessageForm form, BindException errors) throws Exception
        {
            List<Integer> selectedExperimentIds = form.getSelectedExperimentIds();
            PipelineJob job = new PostPanoramaPublicMessageJob(getViewBackgroundInfo(), PipelineService.get().getPipelineRootSetting(ContainerManager.getRoot()),
                    selectedExperimentIds, form.getMessage(), form.getMessageTitle(), form.getTestMode());
            PipelineService.get().queueJob(job);
            return true;
        }

        @Override
        public @NotNull URLHelper getSuccessURL(PanoramaPublicMessageForm form)
        {
            return PageFlowUtil.urlProvider(PipelineUrls.class).urlBegin(getContainer());
        }
    }

    public static class MessageExampleBean
    {
        private ExperimentAnnotations _experimentAnnotations;
        private String _title;
        private HtmlString _markdownMessage;
        private String _message;

        private PanoramaPublicMessageForm _form;

        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public void setExperimentAnnotations(ExperimentAnnotations experimentAnnotations)
        {
            _experimentAnnotations = experimentAnnotations;
        }

        public String getTitle()
        {
            return _title;
        }

        public void setTitle(String title)
        {
            _title = title;
        }

        public HtmlString getMarkdownMessage()
        {
            return _markdownMessage;
        }

        public void setMarkdownMessage(HtmlString markdownMessage)
        {
            _markdownMessage = markdownMessage;
        }

        public String getMessage()
        {
            return _message;
        }

        public void setMessage(String message)
        {
            _message = message;
        }

        public PanoramaPublicMessageForm getForm()
        {
            return _form;
        }

        public void setForm(PanoramaPublicMessageForm form)
        {
            _form = form;
        }
    }

    public static class PanoramaPublicMessageForm
    {
        private String _messageTitle = null;
        private String _message;
        private boolean _testMode;
        private String _selectedIds;
        private String _dataRegionName = null;
        private List<ExperimentAnnotations> _experiments = null;

        public String getMessageTitle()
        {
            return _messageTitle;
        }

        public void setMessageTitle(String messageTitle)
        {
            _messageTitle = messageTitle;
        }

        public String getMessage()
        {
            return _message;
        }

        public void setMessage(String message)
        {
            _message = message;
        }

        public boolean getTestMode()
        {
            return _testMode;
        }

        public void setTestMode(boolean testMode)
        {
            _testMode = testMode;
        }

        public String getSelectedIds()
        {
            return _selectedIds;
        }

        public List<Integer> getSelectedExperimentIds()
        {
            if (_selectedIds == null)
            {
                return Collections.emptyList();
            }
            return Arrays.stream(StringUtils.split(_selectedIds, ",")).map(Integer::parseInt).collect(Collectors.toList());
        }

        public void setSelectedIds(String selectedIds)
        {
            _selectedIds = selectedIds;
        }

        public String getDataRegionName()
        {
            return _dataRegionName;
        }

        public void setDataRegionName(String dataRegionName)
        {
            _dataRegionName = dataRegionName;
        }

        public List<ExperimentAnnotations> getExperiments()
        {
            return _experiments;
        }

        public void setExperiments(List<ExperimentAnnotations> experiments)
        {
            _experiments = experiments;
        }
    }

    public static ActionURL getEditExperimentDetailsURL(Container c, int experimentAnnotationsId, URLHelper returnUrl)
    {
        ActionURL url = new ActionURL(ShowUpdateExperimentAnnotationsAction.class, c);
        url.addParameter("id", experimentAnnotationsId);  // The name of the parameter is important. This is used to populate the TableViewForm (refreshFromDb())
        if(returnUrl != null)
        {
            url.addReturnUrl(returnUrl);
        }
        return url;
    }

    public static ActionURL getDeleteExperimentURL(Container c, int experimentAnnotationsId, URLHelper returnUrl)
    {
        ActionURL url = new ActionURL(DeleteExperimentAnnotationsAction.class, c);
        url.addParameter("id", experimentAnnotationsId);
        if(returnUrl != null)
        {
            url.addReturnUrl(returnUrl);
        }
        return url;
    }

    public static ActionURL getIncludeSubfoldersInExperimentURL(int experimentAnnotationsId, Container container, URLHelper returnUrl)
    {
        ActionURL result = new ActionURL(IncludeSubFoldersInExperimentAction.class, container);
        if (returnUrl != null)
        {
            result.addReturnUrl(returnUrl);
        }
        result.addParameter("id", experimentAnnotationsId);
        return result;
    }

    public static ActionURL getExcludeSubfoldersInExperimentURL(int experimentAnnotationsId, Container container, URLHelper returnUrl)
    {
        ActionURL result = new ActionURL(ExcludeSubFoldersInExperimentAction.class, container);
        if (returnUrl != null)
        {
            result.addReturnUrl(returnUrl);
        }
        result.addParameter("id", experimentAnnotationsId);
        return result;
    }

    public static ActionURL getViewExperimentDetailsURL(int experimentAnnotationsId, Container container)
    {
        ActionURL result = new ActionURL(PanoramaPublicController.ShowExperimentAnnotationsAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        return result;
    }

    public static ActionURL getViewExperimentModificationsURL(int experimentAnnotationsId, Container container)
    {
        ActionURL result = new ActionURL(PanoramaPublicController.ViewExperimentModifications.class, container);
        result.addParameter("id", experimentAnnotationsId);
        return result;
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class ValidateNcbiApiKeyAction extends MutatingApiAction<PrivateDataReminderSettingsForm>
    {
        @Override
        public Object execute(PrivateDataReminderSettingsForm form, BindException errors)
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            response.put("success", true);

            if (!Encryption.isEncryptionPassPhraseSpecified())
            {
                response.put("valid", false);
                response.put("message", PrivateDataReminderSettings.NCBI_API_KEY_REQUIRES_ENCRYPTION);
                return response;
            }

            // An empty field means check the key that is already saved.
            boolean checkingSavedKey = StringUtils.isBlank(form.getNcbiApiKey());
            String apiKey = checkingSavedKey
                    ? PrivateDataReminderSettings.get().getNcbiApiKey()
                    : form.getNcbiApiKey().trim();

            if (StringUtils.isBlank(apiKey))
            {
                response.put("valid", false);
                response.put("message", "Enter a key to validate, or save one first.");
                return response;
            }

            NcbiApiKeyCheck check = NcbiPublicationSearchService.get().checkApiKey(apiKey, LOG);
            response.put("valid", check.isValid());
            if (check.isValid())
            {
                // Validating does not save the key. Inform the user that the key needs to be saved.
                response.put("message", checkingSavedKey
                        ? "NCBI accepted the saved key."
                        : "NCBI accepted this key. Click Save to store it.");
                LOG.info("NCBI accepted an API key entered on the Private Data Reminder Settings page.");
            }
            else
            {
                // The short message is displayed next to the field. NCBI's own message is displayed separately.
                response.put("message", check.isRejected()
                        ? "NCBI rejected this key."
                        : "Could not reach NCBI to check this key.");
                response.put("detail", check.getMessage());
                LOG.warn("Could not confirm an API key entered on the Private Data Reminder Settings page. {}",
                        check.getMessage());
            }
            return response;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class PrivateDataReminderSettingsAction extends FormViewAction<PrivateDataReminderSettingsForm>
    {
        @Override
        public void validateCommand(PrivateDataReminderSettingsForm form, Errors errors)
        {
            if (form.getDelayUntilFirstReminder() == null)
            {
                errors.reject(ERROR_MSG, "Please enter a value for 'Delay until first reminder'.");
            }
            else if (form.getDelayUntilFirstReminder() < 0)
            {
                errors.reject(ERROR_MSG, "Value for 'Delay until first reminder' cannot be less than 0.");
            }
            if (form.getReminderFrequency() == null)
            {
                errors.reject(ERROR_MSG, "Please enter a value for 'Reminder frequency'.");
            }
            else if (form.getReminderFrequency() < 0)
            {
                errors.reject(ERROR_MSG, "Value for 'Reminder frequency' cannot be less than 0.");
            }
            if (form.getExtensionLength() == null)
            {
                errors.reject(ERROR_MSG, "Please enter a value for 'Extension duration'.");
            }
            else if (form.getExtensionLength() < 0)
            {
                errors.reject(ERROR_MSG, "Value for 'Extension duration' cannot be less than 0.");
            }
            if (form.getStopRemindersAfter() != null && form.getStopRemindersAfter() < 1)
            {
                errors.reject(ERROR_MSG, "Value for 'Stop reminders after' must be at least 1, or empty to never stop reminders.");
            }
            if (form.getPublicationSearchFrequency() == null)
            {
                errors.reject(ERROR_MSG, "Please enter a value for 'Publication search frequency'.");
            }
            else if (form.getPublicationSearchFrequency() < 1)
            {
                errors.reject(ERROR_MSG, "Value for 'Publication search frequency' must be at least 1.");
            }
            if (form.getReminderTime() == null)
            {
                errors.reject(ERROR_MSG, "Please enter a value for 'Reminder time'.");
            }
            else if (PrivateDataReminderSettings.parseReminderTime(form.getReminderTime()) == null)
            {
                errors.reject(ERROR_MSG, String.format("'Reminder time' could not be parsed. It must be in the format - %s, e.g. %s.",
                        PrivateDataReminderSettings.REMINDER_TIME_FORMAT, PrivateDataReminderSettings.DEFAULT_REMINDER_TIME));
            }
            if (form.isClearNcbiApiKey() && !StringUtils.isBlank(form.getNcbiApiKey()))
            {
                errors.reject(ERROR_MSG, "Enter a new NCBI API key or select 'Remove the saved key', not both.");
            }
            // saveNcbiApiKey throws without an encryption key. Reject here, before handlePost saves the other settings.
            if ((form.isClearNcbiApiKey() || !StringUtils.isBlank(form.getNcbiApiKey()))
                    && !Encryption.isEncryptionPassPhraseSpecified())
            {
                errors.reject(ERROR_MSG, PrivateDataReminderSettings.NCBI_API_KEY_REQUIRES_ENCRYPTION);
            }
            // Save a new key only if NCBI accepts it.
            if (!errors.hasErrors() && !form.isClearNcbiApiKey() && !StringUtils.isBlank(form.getNcbiApiKey()))
            {
                NcbiApiKeyCheck check = NcbiPublicationSearchService.get().checkApiKey(form.getNcbiApiKey().trim(), LOG);
                String detail = StringUtils.defaultString(check.getMessage());
                if (check.isRejected())
                {
                    LOG.warn("NCBI rejected an API key entered on the Private Data Reminder Settings page. {}", detail);
                    errors.reject(ERROR_MSG, "NCBI rejected this API key, so it was not saved. " + detail);
                }
                else if (!check.isValid())
                {
                    LOG.warn("Could not check an API key entered on the Private Data Reminder Settings page. {}", detail);
                    errors.reject(ERROR_MSG, "Could not check this API key with NCBI, so it was not saved."
                            + " Try again later. " + detail);
                }
            }
        }

        @Override
        public ModelAndView getView(PrivateDataReminderSettingsForm form, boolean reshow, BindException errors) throws Exception
        {
            if (!reshow)
            {
                PrivateDataReminderSettings settings = PrivateDataReminderSettings.get();
                form.setEnabled(settings.isEnableReminders());
                form.setReminderTime(settings.getReminderTimeFormatted());
                form.setDelayUntilFirstReminder(settings.getDelayUntilFirstReminder());
                form.setReminderFrequency(settings.getReminderFrequency());
                form.setExtensionLength(settings.getExtensionLength());
                form.setStopRemindersAfter(settings.getStopRemindersAfter());
                form.setEnablePublicationSearch(settings.isEnablePublicationSearch());
                form.setPublicationSearchFrequency(settings.getPublicationSearchFrequency());
            }

            // Rendered as an attribute, not an input, so the form does not post it back. Set on every render.
            form.setNcbiApiKeySet(PrivateDataReminderSettings.hasNcbiApiKey());

            VBox view = new VBox();
            view.addView(new JspView<>("/org/labkey/panoramapublic/view/privateDataRemindersSettingsForm.jsp", form, errors));
            view.setTitle("Private Data Reminder Settings");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public boolean handlePost(PrivateDataReminderSettingsForm form, BindException errors) throws Exception
        {
            PrivateDataReminderSettings settings = new PrivateDataReminderSettings();
            settings.setEnableReminders(form.isEnabled());
            settings.setReminderTime(PrivateDataReminderSettings.parseReminderTime(form.getReminderTime()));
            settings.setDelayUntilFirstReminder(form.getDelayUntilFirstReminder());
            settings.setReminderFrequency(form.getReminderFrequency());
            settings.setExtensionLength(form.getExtensionLength());
            settings.setStopRemindersAfter(form.getStopRemindersAfter());
            settings.setEnablePublicationSearch(form.isEnablePublicationSearch());
            settings.setPublicationSearchFrequency(form.getPublicationSearchFrequency());
            PrivateDataReminderSettings.save(settings);

            // A blank field leaves the saved key alone, so editing the reminder schedule cannot
            // erase it. Removing a key takes the explicit checkbox.
            if (form.isClearNcbiApiKey())
            {
                PrivateDataReminderSettings.saveNcbiApiKey(null);
            }
            else if (!StringUtils.isBlank(form.getNcbiApiKey()))
            {
                PrivateDataReminderSettings.saveNcbiApiKey(form.getNcbiApiKey());
            }

            PrivateDataMessageScheduler.getInstance().initialize(settings.isEnableReminders());
            return true;
        }

        @Override
        public URLHelper getSuccessURL(PrivateDataReminderSettingsForm privateDataReminderSettingsForm)
        {
            return null;
        }

        @Override
        public ModelAndView getSuccessView(PrivateDataReminderSettingsForm form)
        {
            ActionURL url = new ActionURL(PrivateDataReminderSettingsAction.class, getContainer());
            return new HtmlView(
                    DIV("Private data reminder settings saved!",
                            BR(),
                            new LinkBuilder("Back to Private Data Reminder Settings").href(url).build()));
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            addPanoramaPublicAdminConsoleNav(root, getContainer());
            root.addChild("Private Data Reminder Settings");
        }
    }

    public static class PrivateDataReminderSettingsForm
    {
        private boolean _enabled;
        private String _reminderTime;
        private Integer _extensionLength;
        private Integer _stopRemindersAfter;
        private Integer _reminderFrequency;
        private Integer _delayUntilFirstReminder;
        private boolean _enablePublicationSearch;
        private Integer _publicationSearchFrequency;
        private String _ncbiApiKey;
        private boolean _clearNcbiApiKey;
        private boolean _ncbiApiKeySet;

        public boolean isEnabled()
        {
            return _enabled;
        }

        public void setEnabled(boolean enabled)
        {
            _enabled = enabled;
        }

        public String getReminderTime()
        {
            return _reminderTime;
        }

        public void setReminderTime(String reminderTime)
        {
            _reminderTime = reminderTime;
        }

        public Integer getExtensionLength()
        {
            return _extensionLength;
        }

        public void setExtensionLength(Integer extensionLength)
        {
            _extensionLength = extensionLength;
        }

        public Integer getStopRemindersAfter()
        {
            return _stopRemindersAfter;
        }

        public void setStopRemindersAfter(Integer stopRemindersAfter)
        {
            _stopRemindersAfter = stopRemindersAfter;
        }

        public Integer getReminderFrequency()
        {
            return _reminderFrequency;
        }

        public void setReminderFrequency(Integer reminderFrequency)
        {
            _reminderFrequency = reminderFrequency;
        }

        public Integer getDelayUntilFirstReminder()
        {
            return _delayUntilFirstReminder;
        }

        public void setDelayUntilFirstReminder(Integer delayUntilFirstReminder)
        {
            _delayUntilFirstReminder = delayUntilFirstReminder;
        }

        public boolean isEnablePublicationSearch()
        {
            return _enablePublicationSearch;
        }

        public void setEnablePublicationSearch(boolean enablePublicationSearch)
        {
            _enablePublicationSearch = enablePublicationSearch;
        }

        public Integer getPublicationSearchFrequency()
        {
            return _publicationSearchFrequency;
        }

        public void setPublicationSearchFrequency(Integer publicationSearchFrequency)
        {
            _publicationSearchFrequency = publicationSearchFrequency;
        }

        public String getNcbiApiKey()
        {
            return _ncbiApiKey;
        }

        public void setNcbiApiKey(String ncbiApiKey)
        {
            _ncbiApiKey = ncbiApiKey;
        }

        public boolean isClearNcbiApiKey()
        {
            return _clearNcbiApiKey;
        }

        public void setClearNcbiApiKey(boolean clearNcbiApiKey)
        {
            _clearNcbiApiKey = clearNcbiApiKey;
        }

        public boolean isNcbiApiKeySet()
        {
            return _ncbiApiKeySet;
        }

        public void setNcbiApiKeySet(boolean ncbiApiKeySet)
        {
            _ncbiApiKeySet = ncbiApiKeySet;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public class SendPrivateDataRemindersAction extends FormViewAction<PrivateDataSendReminderForm>
    {
        @Override
        public void validateCommand(PrivateDataSendReminderForm form, Errors errors){}

        @Override
        public ModelAndView getView(PrivateDataSendReminderForm form, boolean reshow, BindException errors) throws Exception
        {
            Journal panoramaPublic = JournalManager.getJournal(getContainer());
            if (panoramaPublic ==  null)
            {
                errors.reject(ERROR_MSG, "Not a Panorama Public folder: " + getContainer().getName());
                return new SimpleErrorView(errors, true);
            }

            // Initialize form with current settings on first view
            if (!reshow)
            {
                // Check the "Search for Publications" box if enabled in the saved settings
                PrivateDataReminderSettings settings = PrivateDataReminderSettings.get();
                form.setSearchPublications(settings.isEnablePublicationSearch());
            }

            QueryView tableView = getPrivateExperimentsQueryView(getViewContext(), getContainer(), getUser());

            form.setDataRegionName(tableView.getDataRegionName());

            JspView<PrivateDataSendReminderForm> jspView = new JspView<>("/org/labkey/panoramapublic/view/sendPrivateDataRemindersForm.jsp", form, errors);
            VBox view = new VBox(jspView, tableView);
            view.setTitle("Send Reminders");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public boolean handlePost(PrivateDataSendReminderForm form, BindException errors) throws Exception
        {
            List<Integer> selectedExperimentIds = form.getSelectedExperimentIds();
            if (selectedExperimentIds.isEmpty())
            {
                errors.reject(ERROR_MSG, "Please select at least one experiment");
                return false;
            }
            PipelineJob job = new PrivateDataReminderJob(getViewBackgroundInfo(),
                    PipelineService.get().getPipelineRootSetting(getContainer()),
                    JournalManager.getJournal(getContainer()),
                    form.getSelectedExperimentIds(),
                    form.getTestMode(),
                    form.isSearchPublications(),
                    form.isIgnoreReminderLimit());
            PipelineService.get().queueJob(job);
            return true;
        }


        @Override
        public URLHelper getSuccessURL(PrivateDataSendReminderForm form)
        {
            return PageFlowUtil.urlProvider(PipelineUrls.class).urlBegin(getContainer());
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Private Data Reminder Settings", new ActionURL(PrivateDataReminderSettingsAction.class, ContainerManager.getRoot()));
            root.addChild("Send Reminders");
        }
    }

    private static @NotNull QueryView getPrivateExperimentsQueryView(ViewContext viewContext, Container container, User user)
    {
        QuerySettings qSettings = new QuerySettings(viewContext, PanoramaPublicSchema.TABLE_EXPERIMENT_ANNOTATIONS,
                PanoramaPublicSchema.TABLE_EXPERIMENT_ANNOTATIONS);
        qSettings.setContainerFilterName(ContainerFilter.Type.CurrentAndSubfolders.name());
        qSettings.setBaseFilter(new SimpleFilter(FieldKey.fromParts("Public"), "No"));

        QueryView tableView = new QueryView(new PanoramaPublicSchema(user, container), qSettings, null);
        tableView.setTitle("Private Panorama Public Datasets");
        tableView.setFrame(WebPartView.FrameType.NONE);
        tableView.disableContainerFilterSelection();
        return tableView;
    }

    public static class PrivateDataSendReminderForm
    {
        private boolean _testMode;
        private boolean _searchPublications;
        private boolean _ignoreReminderLimit;
        private String _selectedIds;
        private String _dataRegionName = null;

        public boolean getTestMode()
        {
            return _testMode;
        }

        public void setTestMode(boolean testMode)
        {
            _testMode = testMode;
        }

        public boolean isSearchPublications()
        {
            return _searchPublications;
        }

        public void setSearchPublications(boolean searchPublications)
        {
            _searchPublications = searchPublications;
        }

        public boolean isIgnoreReminderLimit()
        {
            return _ignoreReminderLimit;
        }

        public void setIgnoreReminderLimit(boolean ignoreReminderLimit)
        {
            _ignoreReminderLimit = ignoreReminderLimit;
        }

        public String getSelectedIds()
        {
            return _selectedIds;
        }

        public List<Integer> getSelectedExperimentIds()
        {
            if (_selectedIds == null)
            {
                return Collections.emptyList();
            }
            return Arrays.stream(StringUtils.split(_selectedIds, ",")).map(Integer::parseInt).collect(Collectors.toList());
        }

        public void setSelectedIds(String selectedIds)
        {
            _selectedIds = selectedIds;
        }

        public String getDataRegionName()
        {
            return _dataRegionName;
        }

        public void setDataRegionName(String dataRegionName)
        {
            _dataRegionName = dataRegionName;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class SearchPublicationsAction extends SimpleViewAction<Object>
    {
        @Override
        public ModelAndView getView(Object form, BindException errors)
        {
            Journal panoramaPublic = JournalManager.getJournal(getContainer());
            if (panoramaPublic == null)
            {
                errors.reject(ERROR_MSG, "Not a Panorama Public folder: " + getContainer().getName());
                return new SimpleErrorView(errors, true);
            }

            QueryView tableView = getPrivateExperimentsQueryView(getViewContext(), getContainer(), getUser());

            SearchPublicationsBean bean = new SearchPublicationsBean();
            bean.setDataRegionName(tableView.getDataRegionName());

            JspView<SearchPublicationsBean> jspView = new JspView<>("/org/labkey/panoramapublic/view/searchPublicationsForm.jsp", bean, errors);
            VBox view = new VBox(jspView, tableView);
            view.setTitle("Search Publications");
            view.setFrame(WebPartView.FrameType.PORTAL);
            return view;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Private Data Reminder Settings", new ActionURL(PrivateDataReminderSettingsAction.class, ContainerManager.getRoot()));
            root.addChild("Search Publications");
        }
    }

    public static class SearchPublicationsBean
    {
        private String _dataRegionName;

        public String getDataRegionName()
        {
            return _dataRegionName;
        }

        public void setDataRegionName(String dataRegionName)
        {
            _dataRegionName = dataRegionName;
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public abstract static class UpdateDatasetStatusAction<FORM extends ShortUrlForm> extends ConfirmAction<FORM>
    {
        protected ExperimentAnnotations _exptAnnotations;
        protected DatasetStatus _datasetStatus;

        protected abstract void doValidationForAction(FORM form, Errors errors);
        protected abstract void updateDatasetStatus(DatasetStatus datasetStatus);
        protected abstract void postNotification();
        protected abstract String getConfirmViewTitle();
        protected abstract Renderable getConfirmViewMessage();

        @Override
        public ModelAndView getConfirmView(FORM form, BindException errors) throws Exception
        {
            setTitle(getConfirmViewTitle());
            HtmlView view = new HtmlView(DIV(
                    DIV(getConfirmViewMessage()),
                    BR(),
                    DIV("Title: " + _exptAnnotations.getTitle()),
                    DIV("Submitted on: " + DateUtil.formatDateTime(_exptAnnotations.getCreated(), PrivateDataReminderSettings.DATE_FORMAT_PATTERN)),
                    DIV("Submitter: " + _exptAnnotations.getSubmitterName())
            ));
            view.setTitle(getConfirmViewTitle());
            return view;
        }

        @Override
        public ModelAndView getFailView(FORM form, BindException errors)
        {
            setTitle(getConfirmViewTitle());
            return super.getFailView(form, errors);
        }

        @Override
        public void validateCommand(FORM form, Errors errors)
        {
            _exptAnnotations = getValidExperimentAnnotations(form, errors);
            if (_exptAnnotations == null)
            {
                return;
            }

            ensureCorrectContainer(getContainer(), _exptAnnotations.getContainer(), getViewContext());

            _datasetStatus = DatasetStatusManager.getForExperiment(_exptAnnotations);

            // Action-specific validation
            doValidationForAction(form, errors);
        }

        @Override
        public boolean handlePost(FORM form, BindException errors) throws Exception
        {
            try(DbScope.Transaction transaction = CoreSchema.getInstance().getSchema().getScope().ensureTransaction())
            {
                // Read and validate again, in case the reminder job or Notify Submitter changed the row after
                // validateCommand read it.
                _datasetStatus = DatasetStatusManager.getForExperiment(_exptAnnotations);
                doValidationForAction(form, errors);
                if (errors.hasErrors())
                {
                    return false;
                }
                if (_datasetStatus == null)
                {
                    _datasetStatus = new DatasetStatus();
                    _datasetStatus.setExperimentAnnotationsId(_exptAnnotations.getId());
                    updateDatasetStatus(_datasetStatus);
                    DatasetStatusManager.save(_datasetStatus, getUser());
                }
                else
                {
                    updateDatasetStatus(_datasetStatus);
                    DatasetStatusManager.update(_datasetStatus, getUser());
                }

                postNotification();

                transaction.commit();
            }

            return true;
        }

        @Override
        public @NotNull URLHelper getSuccessURL(FORM form)
        {
            return PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_exptAnnotations.getContainer());
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class RequestExtensionAction extends UpdateDatasetStatusAction<ShortUrlForm>
    {
        @Override
        protected String getConfirmViewTitle()
        {
            return "Request Extension For Panorama Public Data";
        }

        @Override
        protected Renderable getConfirmViewMessage()
        {
            return DIV("You are requesting an extension for the private data on Panorama Public at ", _exptAnnotations.getShortUrl().renderShortURL());
        }

        private boolean _publicationFound;

        @Override
        protected void doValidationForAction(ShortUrlForm form, Errors errors)
        {
            _publicationFound = false;
            if (_datasetStatus != null)
            {
                PrivateDataReminderSettings settings = PrivateDataReminderSettings.get();
                if (_datasetStatus.deletionRequested())
                {
                    errors.reject(ERROR_MSG, "A deletion request was submitted on " + _datasetStatus.getDeletionRequestedDate()
                            + " for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL());
                }
                // Checked before a current extension, which does not stop reminders about a saved paper.
                else if (_datasetStatus.hasPublicationSuggestion())
                {
                    _publicationFound = true;
                    errors.reject(ERROR_MSG, "An extension cannot be requested for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL()
                            + " because a publication was found for it.");
                }
                else if (settings.isExtensionValid(_datasetStatus))
                {
                    errors.reject(ERROR_MSG, "An extension has already been requested for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL()
                            + ". The extension is valid until " + settings.extensionValidUntilFormatted(_datasetStatus));
                }
            }
        }

        @Override
        public ModelAndView getFailView(ShortUrlForm form, BindException errors)
        {
            PublicationMatch paper = _publicationFound ? PublicationMatch.fromDatasetStatus(_datasetStatus) : null;
            if (paper == null)
            {
                return super.getFailView(form, errors);
            }

            setTitle(getConfirmViewTitle());
            getPageConfig().setTemplate(PageConfig.Template.Dialog);
            ActionURL dismissUrl = new ActionURL(DismissPublicationSuggestionAction.class, _exptAnnotations.getContainer())
                    .addParameter("shortUrlEntityId", _exptAnnotations.getShortUrl().getEntityId().toString())
                    .addParameter("publicationId", paper.getPublicationId())
                    .addParameter("publicationType", paper.getPublicationType().name());
            return new VBox(new SimpleErrorView(errors, false), new HtmlView(DIV(
                    DIV("Publication Found: ",
                            new LinkBuilder(paper.getCitation() != null ? paper.getCitation() : paper.getPublicationIdLabel())
                                    .href(paper.getPublicationUrl()).clearClasses().build()),
                    BR(),
                    DIV("If the paper is not associated with the data, please let us know by clicking ",
                            new LinkBuilder("Dismiss Publication Suggestion").href(dismissUrl).clearClasses().build(), "."),
                    BR(),
                    DIV(PageFlowUtil.generateBackButton(),
                            new ButtonBuilder("Home").href(AppProps.getInstance().getHomePageActionURL()))
            )));
        }

        @Override
        protected void updateDatasetStatus(DatasetStatus datasetStatus)
        {
            datasetStatus.setExtensionRequestedDate(new Date());
            datasetStatus.setReminderCount(0);
        }

        @Override
        protected void postNotification()
        {
            // Post a message to the support thread.
            JournalSubmission submission = SubmissionManager.getSubmissionForExperiment(_exptAnnotations);
            Journal journal = JournalManager.getJournal(submission.getJournalId());
            PanoramaPublicNotification.postPrivateStatusExtensionMessage(journal, submission.getJournalExperiment(), _exptAnnotations, getUser());
        }

        @Override
        public ModelAndView getSuccessView(ShortUrlForm shortUrlForm)
        {
            setTitle("Extension Request Success");
            PrivateDataReminderSettings settings = PrivateDataReminderSettings.get();
            return new HtmlView(DIV("An extension request was successfully submitted for the data at " + _exptAnnotations.getShortUrl().renderShortURL(),
                    DIV("The extension is valid until " + settings.extensionValidUntilFormatted(_datasetStatus)),
                    BR(),
                    DIV(
                            LinkBuilder.labkeyLink("Data Folder", PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_exptAnnotations.getContainer()))
                    )
            ));
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class RequestDeletionAction extends UpdateDatasetStatusAction<ShortUrlForm>
    {
        @Override
        protected String getConfirmViewTitle()
        {
            return "Request Deletion For Panorama Public Data";
        }

        @Override
        protected Renderable getConfirmViewMessage()
        {
            return DIV("You are requesting deletion of the private data on Panorama Public at ",  _exptAnnotations.getShortUrl().renderShortURL());
        }

        @Override
        protected void doValidationForAction(ShortUrlForm form, Errors errors)
        {
            if (_datasetStatus != null)
            {
                if (_datasetStatus.deletionRequested())
                {
                    errors.reject(ERROR_MSG, "A deletion request was already submitted on " + _datasetStatus.getDeletionRequestedDateFormatted()
                            + " for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL());
                }
            }
        }

        @Override
        protected void updateDatasetStatus(DatasetStatus datasetStatus)
        {
            datasetStatus.setDeletionRequestedDate(new Date());
        }

        @Override
        protected void postNotification()
        {
            // Post a message to the support thread.
            JournalSubmission submission = SubmissionManager.getSubmissionForExperiment(_exptAnnotations);
            Journal journal = JournalManager.getJournal(submission.getJournalId());
            PanoramaPublicNotification.postDataDeletionRequestMessage(journal, submission.getJournalExperiment(), _exptAnnotations, getUser());
        }

        @Override
        public ModelAndView getSuccessView(ShortUrlForm shortUrlForm)
        {
            setTitle("Deletion Request Success");
            return new HtmlView(DIV("A deletion request was successfully submitted for the data at " + _exptAnnotations.getShortUrl().renderShortURL(),
                    BR(),
                    DIV(
                            LinkBuilder.labkeyLink("Data Folder", PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_exptAnnotations.getContainer()))
                    )
                ));
        }
    }

    @RequiresAnyOf({AdminPermission.class, PanoramaPublicSubmitterPermission.class})
    public static class DismissPublicationSuggestionAction extends UpdateDatasetStatusAction<DismissPublicationForm>
    {
        private PublicationMatch _publicationMatch;
        private boolean _formHasPublication;

        @Override // Override to prevent ClassCastException
        public boolean handlePost(DismissPublicationForm form, BindException errors) throws Exception
        {
            return super.handlePost(form, errors);
        }

        @Override
        protected void doValidationForAction(DismissPublicationForm form, Errors errors)
        {
            _publicationMatch = PublicationMatch.fromDatasetStatus(_datasetStatus);
            _formHasPublication = form.getPublicationId() != null;

            if (_publicationMatch == null)
            {
                errors.reject(ERROR_MSG, "No publication suggestion exists for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL());
            }
            else if (_formHasPublication && (!form.getPublicationId().equals(_publicationMatch.getPublicationId())
                    || !_publicationMatch.getPublicationType().name().equals(form.getPublicationType())))
            {
                errors.reject(ERROR_MSG, "The publication suggestion for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL()
                        + " has changed. The current suggestion is " + _publicationMatch.getPublicationIdLabel()
                        + ". Please use the Dismiss Publication Suggestion link in the latest message.");
            }
            else if (_datasetStatus.getUserDismissedPublication() != null)
            {
                errors.reject(ERROR_MSG, "The publication suggestion for the data with short URL " + _exptAnnotations.getShortUrl().renderShortURL()
                        + " has already been dismissed");
            }
        }

        @Override
        protected String getConfirmViewTitle()
        {
            return "Dismiss Publication Suggestion";
        }

        @Override
        protected Renderable getConfirmViewMessage()
        {
            fetchCitation();
            String publicationRef = _publicationMatch.getCitation() != null
                    ? _publicationMatch.getCitation()
                    : _publicationMatch.getPublicationIdLabel();
            return DIV("You are dismissing the publication suggestion for your data on Panorama Public at "
                    , _exptAnnotations.getShortUrl().renderShortURL()
                    , BR()
                    , "We will no longer suggest the following publication for this dataset - "
                    , BR(),
                    publicationRef,
                    // A Dismiss link in a message posted before the link included the publication ID. Post the
                    // ID of the publication shown on this page, so that the POST is rejected if a different
                    // publication was saved since.
                    _formHasPublication ? null : INPUT(at(type, "hidden", name, "publicationId", value, _publicationMatch.getPublicationId())),
                    _formHasPublication ? null : INPUT(at(type, "hidden", name, "publicationType", value, _publicationMatch.getPublicationType().name())));
        }

        // Fetch the citation from NCBI. If NCBI is unavailable, the publication ID label will be used as a fallback.
        private void fetchCitation()
        {
            if (_publicationMatch != null && _publicationMatch.getCitation() == null)
            {
                try
                {
                    String citation = NcbiPublicationSearchService.get().getCitation(_publicationMatch.getPublicationId(), _publicationMatch.getPublicationType());
                    if (!StringUtils.isBlank(citation))
                    {
                        _publicationMatch.setCitation(citation);
                    }
                }
                catch (Exception e)
                {
                    LOG.warn("Failed to fetch citation for {}: {}", _publicationMatch.getPublicationIdLabel(), e.getMessage());
                }
            }
        }

        @Override
        protected void updateDatasetStatus(DatasetStatus datasetStatus)
        {
            datasetStatus.setUserDismissedPublication(new Date());
            datasetStatus.setReminderCount(0);
        }

        @Override
        protected void postNotification()
        {
            fetchCitation();
            // Post a message to the support thread.
            JournalSubmission submission = SubmissionManager.getSubmissionForExperiment(_exptAnnotations);
            Journal journal = JournalManager.getJournal(submission.getJournalId());
            PanoramaPublicNotification.postPublicationDismissalMessage(journal, submission.getJournalExperiment(), _exptAnnotations, getUser(), _publicationMatch);
        }

        @Override
        public ModelAndView getSuccessView(DismissPublicationForm form)
        {
            setTitle("Publication Suggestion Dismissed");
            return new HtmlView(DIV("The publication suggestion has been dismissed for the data at " + _exptAnnotations.getShortUrl().renderShortURL(),
                    BR(),
                    DIV(
                            LinkBuilder.labkeyLink("Data Folder", PageFlowUtil.urlProvider(ProjectUrls.class).getBeginURL(_exptAnnotations.getContainer()))
                    )
            ));
        }
    }

    public static class DismissPublicationForm extends ShortUrlForm
    {
        private String _publicationId;
        private String _publicationType;

        public String getPublicationId()
        {
            return _publicationId;
        }

        public void setPublicationId(String publicationId)
        {
            _publicationId = publicationId;
        }

        public String getPublicationType()
        {
            return _publicationType;
        }

        public void setPublicationType(String publicationType)
        {
            _publicationType = publicationType;
        }
    }

    public static class ShortUrlForm
    {
        private String _shortUrlEntityId;

        public String getShortUrlEntityId()
        {
            return _shortUrlEntityId;
        }

        public void setShortUrlEntityId(String shortUrlEntityId)
        {
            _shortUrlEntityId = shortUrlEntityId;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class SearchPublicationsForDatasetAction extends SimpleViewAction<ExperimentIdForm>
    {
        private ExperimentAnnotations _exptAnnotations;

        @Override
        public ModelAndView getView(ExperimentIdForm form, BindException errors)
        {
            _exptAnnotations = getValidExperiment(form, getContainer(), getViewContext(), errors);
            if (_exptAnnotations == null)
            {
                return new SimpleErrorView(errors);
            }

            List<PublicationMatch> matches;
            try
            {
                matches = NcbiPublicationSearchService.get().searchForPublication(_exptAnnotations, NcbiPublicationSearchService.MAX_RESULTS, null, true);
            }
            catch (Exception e)
            {
                LOG.error("Error searching for publications for experiment {}", _exptAnnotations.getId(), e);
                errors.reject(ERROR_MSG, "Error searching for publications: " + e.getMessage());
                return new SimpleErrorView(errors);
            }

            DatasetStatus datasetStatus = DatasetStatusManager.getForExperiment(_exptAnnotations);

            // Check if any displayed match was dismissed by the user

            String dismissedPubId = null;
            if (datasetStatus != null)
            {
                dismissedPubId = matches.stream()
                        .map(PublicationMatch::getPublicationId)
                        .filter(datasetStatus::isPublicationDismissed)
                        .findFirst()
                        .orElse(null);
            }
            boolean showDismissedColumn = dismissedPubId != null;

            SearchPublicationsForDatasetBean bean = new SearchPublicationsForDatasetBean(_exptAnnotations, matches, showDismissedColumn, dismissedPubId);
            JspView<SearchPublicationsForDatasetBean> jspView = new JspView<>("/org/labkey/panoramapublic/view/searchPublicationsForDataset.jsp", bean, errors);
            jspView.setFrame(WebPartView.FrameType.PORTAL);
            jspView.setTitle("Publications Matches for Dataset");
            return jspView;
        }

        @Override
        public void addNavTrail(NavTree root)
        {
            root.addChild("Publication Matches for Dataset");
        }
    }

    public static class SearchPublicationsForDatasetBean
    {
        private final ExperimentAnnotations _experimentAnnotations;
        private final List<PublicationMatch> _matches;
        private final boolean _showDismissedColumn;
        private final String _dismissedPubId;

        public SearchPublicationsForDatasetBean(ExperimentAnnotations experimentAnnotations, List<PublicationMatch> matches,
                                                boolean showDismissedColumn, String dismissedPubId)
        {
            _experimentAnnotations = experimentAnnotations;
            _matches = matches;
            _showDismissedColumn = showDismissedColumn;
            _dismissedPubId = dismissedPubId;
        }

        public ExperimentAnnotations getExperimentAnnotations()
        {
            return _experimentAnnotations;
        }

        public List<PublicationMatch> getMatches()
        {
            return _matches;
        }

        public boolean isShowDismissedColumn()
        {
            return _showDismissedColumn;
        }

        public String getDismissedPubId()
        {
            return _dismissedPubId;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class SearchPublicationsForDatasetApiAction extends ReadOnlyApiAction<ExperimentIdForm>
    {
        @Override
        public Object execute(ExperimentIdForm form, BindException errors)
        {
            ApiSimpleResponse response = new ApiSimpleResponse();
            ExperimentAnnotations expAnnotations = form.lookupExperiment();
            if (expAnnotations == null)
            {
                response.put("success", false);
                response.put("error", "No experiment found for Id " + form.getId());
                return response;
            }

            try
            {
                List<PublicationMatch> matches = NcbiPublicationSearchService.get().searchForPublication(expAnnotations, NcbiPublicationSearchService.MAX_RESULTS, null, false);
                response.put("success", true);
                response.put("papersFound", matches.size());

                List<JSONObject> matchList = new ArrayList<>();
                for (PublicationMatch match : matches)
                {
                    matchList.add(match.toJson());
                }
                response.put("matches", matchList);
            }
            catch (Exception e)
            {
                LOG.error("Error searching for publications for experiment {}", form.getId(), e);
                response.put("success", false);
                response.put("error", "Error searching for publications: " + e.getMessage());
            }

            return response;
        }
    }

    @RequiresPermission(AdminOperationsPermission.class)
    public static class NotifySubmitterOfPublicationAction extends FormHandlerAction<NotifySubmitterForm>
    {
        private Container _announcementsContainer;
        private Announcement _announcement;

        @Override
        public void validateCommand(NotifySubmitterForm form, Errors errors)
        {
            if (form.getId() <= 0)
            {
                errors.reject(ERROR_MSG, "Missing experiment annotations ID");
            }
            if (StringUtils.isBlank(form.getPublicationId()))
            {
                errors.reject(ERROR_MSG, "No publication was selected");
            }
        }

        @Override
        public boolean handlePost(NotifySubmitterForm form, BindException errors) throws Exception
        {
            ExperimentAnnotations exptAnnotations = ExperimentAnnotationsManager.get(form.getId());
            if (exptAnnotations == null)
            {
                errors.reject(ERROR_MSG, "No experiment found for Id " + form.getId());
                return false;
            }
            ensureCorrectContainer(getContainer(), exptAnnotations.getContainer(), getViewContext());

            // Check if the user has already dismissed this publication suggestion
            DatasetStatus datasetStatus = DatasetStatusManager.getForExperiment(exptAnnotations);
            if (datasetStatus != null && datasetStatus.isPublicationDismissed(form.getPublicationId()))
            {
                errors.reject(ERROR_MSG, "The user has already dismissed the publication suggestion "
                        + datasetStatus.getPublicationIdLabel()
                        + " for this dataset.");
                return false;
            }

            DB pubType = DB.fromString(form.getPublicationType());
            if (pubType == null)
            {
                errors.reject(ERROR_MSG, "Invalid publication type: " + form.getPublicationType());
                return false;
            }

            // Reconstruct PublicationMatch from form fields
            String citation = NcbiPublicationSearchService.get().getCitation(form.getPublicationId(), pubType);
            PublicationMatch selectedMatch = PublicationMatch.fromMatchInfo(form.getPublicationId(), pubType, form.getMatchInfo(), citation);

            // Post notification
            JournalSubmission submission = SubmissionManager.getSubmissionForExperiment(exptAnnotations);
            if (submission == null)
            {
                errors.reject(ERROR_MSG, "No journal submission found for experiment " + exptAnnotations.getId());
                return false;
            }
            Journal journal = JournalManager.getJournal(submission.getJournalId());
            if (journal == null)
            {
                errors.reject(ERROR_MSG, "No journal found for submission");
                return false;
            }

            _announcementsContainer = journal.getSupportContainer();
            _announcement = submission.getAnnouncement(AnnouncementService.get(), _announcementsContainer, getUser());
            if (_announcement == null)
            {
                errors.reject(ERROR_MSG, "No support thread found for this submission");
                return false;
            }

            User submitter = exptAnnotations.getSubmitterUser();
            if (submitter == null)
            {
                errors.reject(ERROR_MSG, "Could not find submitter for experiment " + exptAnnotations.getId());
                return false;
            }

            List<User> notifyUsers = new ArrayList<>();
            notifyUsers.add(submitter);
            if (exptAnnotations.getLabHeadUser() != null)
            {
                notifyUsers.add(exptAnnotations.getLabHeadUser());
            }

            try (DbScope.Transaction transaction = PanoramaPublicManager.getSchema().getScope().ensureTransaction())
            {
                PanoramaPublicNotification.postPrivateDataReminderMessage(
                        journal, submission, exptAnnotations, submitter, getUser(), notifyUsers,
                        _announcement, _announcementsContainer, getUser(), selectedMatch);

                // Read again so that a change the reminder job saved during the NCBI citation request is not overwritten.
                datasetStatus = DatasetStatusManager.getForExperiment(exptAnnotations);
                if (datasetStatus == null)
                {
                    datasetStatus = new DatasetStatus();
                    datasetStatus.setExperimentAnnotationsId(exptAnnotations.getId());
                }
                datasetStatus.setPotentialPublicationId(form.getPublicationId());
                datasetStatus.setPublicationType(pubType.name());
                datasetStatus.setPublicationMatchInfo(form.getMatchInfo());
                datasetStatus.setCitation(selectedMatch.getCitation());
                datasetStatus.setUserDismissedPublication(null);
                datasetStatus.setLastReminderDate(new Date());

                if (datasetStatus.getId() == 0)
                {
                    DatasetStatusManager.save(datasetStatus, getUser());
                }
                else
                {
                    DatasetStatusManager.update(datasetStatus, getUser());
                }
                transaction.commit();
            }

            return true;
        }

        @Override
        public ActionURL getSuccessURL(NotifySubmitterForm form)
        {
            return new ActionURL("announcements", "thread", _announcementsContainer)
                    .addParameter("rowId", _announcement.getRowId());
        }
    }

    public static class NotifySubmitterForm extends IdForm
    {
        private String _publicationId;
        private String _publicationType;
        private String _matchInfo;

        public String getPublicationId()
        {
            return _publicationId;
        }

        public void setPublicationId(String publicationId)
        {
            _publicationId = publicationId;
        }

        public String getPublicationType()
        {
            return _publicationType;
        }

        public void setPublicationType(String publicationType)
        {
            _publicationType = publicationType;
        }

        public String getMatchInfo()
        {
            return _matchInfo;
        }

        public void setMatchInfo(String matchInfo)
        {
            _matchInfo = matchInfo;
        }

    }

    private static ExperimentAnnotations getValidExperimentAnnotations(ShortUrlForm shortUrlForm, Errors errors)
    {
        String shortUrlEntityId = shortUrlForm.getShortUrlEntityId();
        if (StringUtils.isBlank(shortUrlEntityId))
        {
            errors.reject(ERROR_MSG, "ShortUrl is missing");
            return null;
        }

        ShortURLRecord shortUrl = ShortURLService.get().getForEntityId(shortUrlEntityId);
        if (shortUrl == null)
        {
            errors.reject(ERROR_MSG, "Cannot find a shortUrl for entityId " + shortUrlEntityId);
            return null;
        }

        ExperimentAnnotations exptAnnotations = ExperimentAnnotationsManager.getExperimentForShortUrl(shortUrl);
        if (exptAnnotations == null)
        {
            errors.reject(ERROR_MSG, "Unable to find an experiment for short URL: " + shortUrl.renderShortURL());
            return null;
        }

        if (exptAnnotations.isPublic())
        {
            errors.reject(ERROR_MSG, "Data for short URL " + shortUrl.renderShortURL() + " is public. Status cannot be changed.");
            return null;
        }

        return exptAnnotations;
    }

    public static ActionURL getCopyExperimentURL(int experimentAnnotationsId, int journalId, Container container)
    {
        ActionURL result = new ActionURL(PanoramaPublicController.CopyExperimentAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        result.addParameter("journalId", journalId);
        return result;
    }

    public static ActionURL getSubmitExperimentURL(int experimentAnnotationsId, Container container, boolean keepPrivate, boolean getPxId)
    {
        ActionURL result = new ActionURL(PublishExperimentAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        result.addParameter("keepPrivate", keepPrivate);
        result.addParameter("getPxid", getPxId);
        return result;
    }

    public static ActionURL getSubmitExperimentURL(int experimentAnnotationsId, Container container)
    {
        return getSubmitExperimentURL(experimentAnnotationsId, container, true, true);
    }

    public static ActionURL getUpdateSubmissionURL(int experimentAnnotationsId, int journalId, Container container, boolean keepPrivate, boolean getPxId)
    {
        ActionURL result = new ActionURL(UpdateSubmissionAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        result.addParameter("journalId", journalId);
        result.addParameter("keepPrivate", keepPrivate);
        result.addParameter("getPxid", getPxId);
        return result;
    }

    public static ActionURL getDataValidationCheckUrl(int experimentAnnotationsId, Container container, boolean notSubmitting)
    {
        ActionURL result = new ActionURL(DataValidationCheckAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        result.addParameter("notSubmitting", notSubmitting);
        return result;
    }

    public static ActionURL getResubmitExperimentURL(int experimentAnnotationsId, int journalId, Container container, boolean keepPrivate , boolean getPxId)
    {
        ActionURL result = new ActionURL(ResubmitExperimentAction.class, container);
        result.addParameter("id", experimentAnnotationsId);
        result.addParameter("journalId", journalId);
        result.addParameter("keepPrivate", keepPrivate);
        result.addParameter("getPxid", getPxId);
        return result;
    }

    public static ActionURL getEditSpecLibInfoURL(int experimentAnnotationsId, long specLibId, @Nullable Integer specLibInfoId, Container container)
    {
        ActionURL editUrl = new ActionURL(PanoramaPublicController.EditSpecLibInfoAction.class, container);
        editUrl.addParameter("id", experimentAnnotationsId);
        editUrl.addParameter("specLibId", specLibId);
        if (specLibInfoId != null)
        {
            editUrl.addParameter("specLibInfoId", specLibInfoId);
        }
        return editUrl;
    }

    public static ActionURL getDeleteSpecLibInfoURL(int experimentAnnotationsId, int specLibInfoId, Container container)
    {
        ActionURL deleteUrl = new ActionURL(PanoramaPublicController.DeleteSpecLibInfoAction.class, container);
        deleteUrl.addParameter("id", experimentAnnotationsId);
        deleteUrl.addParameter("specLibInfoId", specLibInfoId);
        return deleteUrl;
    }

    public static ActionURL getSubmitPxValidationJobUrl(ExperimentAnnotations exptAnnotations, Container container)
    {
        return new ActionURL(SubmitPxValidationJobAction.class, container).addParameter("id", exptAnnotations.getId());
    }

    public static ActionURL getPxValidationStatusUrl(int experimentAnnotationsId, int validationId, Container container)
    {
        return getPxValidationStatusUrl(experimentAnnotationsId, validationId, container, true);
    }

    public static ActionURL getPxValidationStatusUrlNotForSubmit(int experimentAnnotationsId, int validationId, Container container)
    {
        return getPxValidationStatusUrl(experimentAnnotationsId, validationId, container, false);
    }

    private static ActionURL getPxValidationStatusUrl(int experimentAnnotationsId, int validationId, Container container, boolean forSubmit)
    {
        ActionURL url = new ActionURL(PxValidationStatusAction.class, container);
        url.addParameter("id", experimentAnnotationsId);
        url.addParameter("validationId", validationId);
        if (!forSubmit)
        {
            url.addParameter("forSubmit", false);
        }
        return url;
    }

    public static ActionURL getMakePublicUrl(int experimentAnnotationsId, Container container)
    {
        return new ActionURL(PanoramaPublicController.MakePublicAction.class, container).addParameter("id", experimentAnnotationsId);
    }

    public static ActionURL getAddCatalogEntryUrl(ExperimentAnnotations expAnnotations)
    {
        return new ActionURL(PanoramaPublicController.AddCatalogEntryAction.class, expAnnotations.getContainer())
                .addParameter("id", expAnnotations.getId());
    }

    public static ActionURL getViewCatalogEntryUrl(ExperimentAnnotations expAnnotations, CatalogEntry entry)
    {
        return new ActionURL(PanoramaPublicController.ViewCatalogEntryAction.class, expAnnotations.getContainer())
                .addParameter("id", entry.getId());
    }

    public static ActionURL getCatalogImageDownloadUrl(ExperimentAnnotations expAnnotations, String filename)
    {
        return new ActionURL(CatalogImageDownloadAction.class, expAnnotations.getContainer())
                .addParameter("entityId", expAnnotations.getShortUrl().getEntityId().toString())
                .addParameter("name", filename);
    }

    // ======================== Support actions for Selenium tests ========================

    // These actions swap the process-wide NCBI publication search service to a mock so that Selenium tests
    // run without calling the live NCBI API, and restore the settings a test changed. They must never be
    // reachable on a production server (non-dev-mode)
    private static void requireDevModeForTestSupport()
    {
        if (!AppProps.getInstance().isDevMode())
        {
            throw new NotFoundException("Selenium test support actions are only available on a server running in dev mode.");
        }
    }

    @RequiresSiteAdmin
    public static class SetupMockNcbiServiceAction extends MutatingApiAction<Object>
    {
        @Override
        public Object execute(Object form, BindException errors)
        {
            requireDevModeForTestSupport();
            NcbiPublicationSearchServiceImpl.setInstance(new MockNcbiPublicationSearchService());
            return new ApiSimpleResponse("mock", true);
        }
    }

    @RequiresSiteAdmin
    public static class RestoreNcbiServiceAction extends MutatingApiAction<Object>
    {
        @Override
        public Object execute(Object form, BindException errors)
        {
            requireDevModeForTestSupport();
            NcbiPublicationSearchServiceImpl.setInstance(new NcbiPublicationSearchServiceImpl());
            return new ApiSimpleResponse("restored", true);
        }
    }

    @RequiresSiteAdmin
    public static class RegisterMockPublicationAction extends MutatingApiAction<RegisterMockPublicationForm>
    {
        @Override
        public Object execute(RegisterMockPublicationForm form, BindException errors)
        {
            requireDevModeForTestSupport();
            NcbiPublicationSearchService service = NcbiPublicationSearchServiceImpl.getInstance();
            if (!(service instanceof MockNcbiPublicationSearchService mock))
            {
                errors.reject(ERROR_MSG, "Mock NCBI service is not available. Call setupMockNcbiService first.");
                return null;
            }
            mock.register(form.getDatabase(), form.getId(), form.getSearchKey(),
                    form.getPmid(), form.getTitle(), form.getAuthors(),
                    form.getPubDate(), form.getSource(), form.getJournalFull(),
                    form.getCitation());
            return new ApiSimpleResponse("registered", true);
        }
    }

    public static class RegisterMockPublicationForm
    {
        private String _database;
        private String _id;
        private String _searchKey;
        private String _pmid;
        private String _title;
        private String _authors;
        private String _pubDate;
        private String _source;
        private String _journalFull;
        private String _citation;

        public String getDatabase() { return _database; }
        public void setDatabase(String database) { _database = database; }

        public String getId() { return _id; }
        public void setId(String id) { _id = id; }

        public String getSearchKey() { return _searchKey; }
        public void setSearchKey(String searchKey) { _searchKey = searchKey; }

        public String getPmid() { return _pmid; }
        public void setPmid(String pmid) { _pmid = pmid; }

        public String getTitle() { return _title; }
        public void setTitle(String title) { _title = title; }

        public String getAuthors() { return _authors; }
        public void setAuthors(String authors) { _authors = authors; }

        public String getPubDate() { return _pubDate; }
        public void setPubDate(String pubDate) { _pubDate = pubDate; }

        public String getSource() { return _source; }
        public void setSource(String source) { _source = source; }

        public String getJournalFull() { return _journalFull; }
        public void setJournalFull(String journalFull) { _journalFull = journalFull; }

        public String getCitation() { return _citation; }
        public void setCitation(String citation) { _citation = citation; }
    }

    /**
     * Restores the Private Data Reminder Settings a Selenium test changed, without loading a page, so a test's
     * cleanup leaves the failed page in the browser for the failure screenshot. Only the settings that are
     * passed in are changed, except stopRemindersAfter. It is always set, and a missing value means reminders
     * never stop.
     */
    @RequiresSiteAdmin
    public static class RestorePrivateDataReminderSettingsAction extends MutatingApiAction<RestorePrivateDataReminderSettingsForm>
    {
        @Override
        public Object execute(RestorePrivateDataReminderSettingsForm form, BindException errors)
        {
            requireDevModeForTestSupport();
            PrivateDataReminderSettings settings = PrivateDataReminderSettings.get();
            if (form.getExtensionLength() != null)
            {
                settings.setExtensionLength(form.getExtensionLength());
            }
            settings.setStopRemindersAfter(form.getStopRemindersAfter());
            if (form.getDelayUntilFirstReminder() != null)
            {
                settings.setDelayUntilFirstReminder(form.getDelayUntilFirstReminder());
            }
            if (form.getReminderFrequency() != null)
            {
                settings.setReminderFrequency(form.getReminderFrequency());
            }
            if (form.getEnablePublicationSearch() != null)
            {
                settings.setEnablePublicationSearch(form.getEnablePublicationSearch());
            }
            if (form.getPublicationSearchFrequency() != null)
            {
                settings.setPublicationSearchFrequency(form.getPublicationSearchFrequency());
            }
            PrivateDataReminderSettings.save(settings);
            // hasNcbiApiKey is false on a server with no encryption key, where saveNcbiApiKey throws.
            if (form.isClearNcbiApiKey() && PrivateDataReminderSettings.hasNcbiApiKey())
            {
                PrivateDataReminderSettings.saveNcbiApiKey(null);
            }
            return new ApiSimpleResponse("restored", true);
        }
    }

    public static class RestorePrivateDataReminderSettingsForm
    {
        private Integer _extensionLength;
        private Integer _stopRemindersAfter;
        private Integer _delayUntilFirstReminder;
        private Integer _reminderFrequency;
        private Boolean _enablePublicationSearch;
        private Integer _publicationSearchFrequency;
        private boolean _clearNcbiApiKey;

        public Integer getExtensionLength() { return _extensionLength; }
        public void setExtensionLength(Integer extensionLength) { _extensionLength = extensionLength; }

        public Integer getStopRemindersAfter() { return _stopRemindersAfter; }
        public void setStopRemindersAfter(Integer stopRemindersAfter) { _stopRemindersAfter = stopRemindersAfter; }

        public Integer getDelayUntilFirstReminder() { return _delayUntilFirstReminder; }
        public void setDelayUntilFirstReminder(Integer delayUntilFirstReminder) { _delayUntilFirstReminder = delayUntilFirstReminder; }

        public Integer getReminderFrequency() { return _reminderFrequency; }
        public void setReminderFrequency(Integer reminderFrequency) { _reminderFrequency = reminderFrequency; }

        public Boolean getEnablePublicationSearch() { return _enablePublicationSearch; }
        public void setEnablePublicationSearch(Boolean enablePublicationSearch) { _enablePublicationSearch = enablePublicationSearch; }

        public Integer getPublicationSearchFrequency() { return _publicationSearchFrequency; }
        public void setPublicationSearchFrequency(Integer publicationSearchFrequency) { _publicationSearchFrequency = publicationSearchFrequency; }

        public boolean isClearNcbiApiKey() { return _clearNcbiApiKey; }
        public void setClearNcbiApiKey(boolean clearNcbiApiKey) { _clearNcbiApiKey = clearNcbiApiKey; }
    }

    public static class TestCase extends AbstractActionPermissionTest
    {
        @Override
        public void testActionPermissions()
        {
            User user = TestContext.get().getUser();
            assertTrue(user.hasSiteAdminPermission());

            // @RequiresPermission(AdminPermission.class)
            assertForAdminPermission(user,
                new PublishExperimentAction(),
                new UpdateSubmissionAction(),
                new DeleteSubmissionAction(),
                new ResubmitExperimentAction(),
                new PxXmlSummaryAction(),
                new DataValidationCheckAction()
            );

            // @RequiresPermission(AdminOperationsPermission.class)
            assertForAdminOperationsPermission(user,
                new CreateJournalGroupAction(),
                new JournalGroupDetailsAction(),
                new DeleteJournalGroupAction(),
                new GetPxActionsAction(),
                new ExportPxXmlAction(),
                new UpdatePxDetailsAction(),
                new PrivateDataReminderSettingsAction()
            );

            // @AdminConsoleAction
            // @RequiresPermission(AdminOperationsPermission.class)
            assertForAdminOperationsPermission(ContainerManager.getRoot(), user,
                new PanoramaPublicAdminViewAction()
            );
        }
    }
}

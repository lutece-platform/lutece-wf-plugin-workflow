/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.workflow.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.iterators.EntrySetMapIterator;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

import com.fasterxml.jackson.core.JsonProcessingException;

import fr.paris.lutece.api.user.User;
import fr.paris.lutece.plugins.workflow.business.prerequisite.PrerequisiteDTO;
import fr.paris.lutece.plugins.workflow.business.task.TaskRemovalListenerService;
import fr.paris.lutece.plugins.workflow.service.ActionResourceIdService;
import fr.paris.lutece.plugins.workflow.service.WorkflowGraphExportService;
import fr.paris.lutece.plugins.workflow.service.json.UnknownTaskTypeException;
import fr.paris.lutece.plugins.workflow.service.json.WorkflowJsonService;
import fr.paris.lutece.plugins.workflow.utils.WorkflowCycleUtils;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.action.ActionFilter;
import fr.paris.lutece.plugins.workflowcore.business.config.ITaskConfig;
import fr.paris.lutece.plugins.workflowcore.business.icon.Icon;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.Prerequisite;
import fr.paris.lutece.plugins.workflowcore.business.state.State;
import fr.paris.lutece.plugins.workflowcore.business.state.StateFilter;
import fr.paris.lutece.plugins.workflowcore.business.task.ITaskType;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.business.workflow.WorkflowFilter;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.config.ITaskConfigService;
import fr.paris.lutece.plugins.workflowcore.service.icon.IIconService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IAutomaticActionPrerequisiteService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IPrerequisiteManagementService;
import fr.paris.lutece.plugins.workflowcore.service.state.IStateService;
import fr.paris.lutece.plugins.workflowcore.service.task.ITask;
import fr.paris.lutece.plugins.workflowcore.web.task.TaskConfigNotSavedException;
import fr.paris.lutece.plugins.workflowcore.service.task.ITaskFactory;
import fr.paris.lutece.plugins.workflowcore.service.task.ITaskService;
import fr.paris.lutece.plugins.workflowcore.service.workflow.IWorkflowService;
import fr.paris.lutece.plugins.workflowcore.web.task.ITaskComponentManager;
import fr.paris.lutece.portal.business.rbac.RBAC;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.admin.AdminUserService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.web.constants.Messages;
import fr.paris.lutece.portal.service.message.MessageHtml;
import fr.paris.lutece.portal.service.rbac.RBACService;
import fr.paris.lutece.portal.service.security.AccessLoggerConstants;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.service.template.HtmlMarkup;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.portal.service.util.AppPathService;
import fr.paris.lutece.portal.service.util.AppPropertiesService;
import fr.paris.lutece.portal.service.workflow.WorkflowRemovalListenerService;
import fr.paris.lutece.portal.service.workgroup.AdminWorkgroupService;
import fr.paris.lutece.portal.util.mvc.utils.MVCUtils;
import fr.paris.lutece.portal.web.admin.PluginAdminPageJspBean;
import fr.paris.lutece.portal.web.constants.Parameters;
import fr.paris.lutece.portal.web.upload.MultipartHttpServletRequest;
import fr.paris.lutece.portal.web.util.LocalizedPaginator;
import fr.paris.lutece.util.ErrorMessage;
import fr.paris.lutece.util.ReferenceList;
import fr.paris.lutece.util.file.FileUtil;
import fr.paris.lutece.util.html.AbstractPaginator;
import fr.paris.lutece.util.html.HtmlTemplate;
import fr.paris.lutece.util.method.MethodUtil;
import fr.paris.lutece.util.sort.AttributeComparator;
import fr.paris.lutece.util.url.UrlItem;
import jakarta.enterprise.context.SessionScoped;
import jakarta.enterprise.inject.spi.CDI;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * class ManageDirectoryJspBean
 */
@SessionScoped
@Named
public class WorkflowJspBean extends PluginAdminPageJspBean
{
    private static final Logger LOGGER = LogManager.getLogger( );
    /**
     * Right to manage workflows
     */
    public static final String RIGHT_MANAGE_WORKFLOW = "WORKFLOW_MANAGEMENT";
    private static final long serialVersionUID = -3521312136519134434L;

    // jsp
    private static final String JSP_MODIFY_WORKFLOW = "jsp/admin/plugins/workflow/ModifyWorkflow.jsp";
    private static final String JSP_MODIFY_TASK = "jsp/admin/plugins/workflow/ModifyTask.jsp";
    private static final String JSP_MODIFY_ACTION = "jsp/admin/plugins/workflow/ModifyAction.jsp";
    private static final String JSP_MODIFY_REFLEXIVE_ACTION = "jsp/admin/plugins/workflow/GetModifyReflexiveAction.jsp";
    private static final String JSP_DO_REMOVE_WORKFLOW = "jsp/admin/plugins/workflow/DoRemoveWorkflow.jsp";
    private static final String JSP_DO_REMOVE_STATE = "jsp/admin/plugins/workflow/DoRemoveState.jsp";
    private static final String JSP_DO_CHANGE_ORDER_STATE = "jsp/admin/plugins/workflow/DoChangeOrderState.jsp";
    private static final String JSP_DO_CHANGE_ORDER_ACTION = "jsp/admin/plugins/workflow/DoChangeOrderAction.jsp";
    private static final String JSP_DO_CHANGE_ORDER_TASK = "jsp/admin/plugins/workflow/DoChangeOrderTask.jsp";
    private static final String JSP_DO_UPDATE_TASK_ORDER = "jsp/admin/plugins/workflow/DoUpdateTaskOrder.jsp";
    private static final String JSP_DO_UPDATE_ACTION_ORDER = "jsp/admin/plugins/workflow/DoUpdateActionOrder.jsp";
    private static final String JSP_DO_UPDATE_STATE_ORDER = "jsp/admin/plugins/workflow/DoUpdateStateOrder.jsp";
    private static final String MARK_TOKEN_UPDATE_STATE_ORDER = "token_update_state_order";
    private static final String MARK_TOKEN_UPDATE_ACTION_ORDER = "token_update_action_order";
    private static final String JSP_DO_REMOVE_ACTION = "jsp/admin/plugins/workflow/DoRemoveAction.jsp";
    private static final String JSP_DO_COPY_WORKFLOW = "jsp/admin/plugins/workflow/DoCopyWorkflow.jsp";
    private static final String JSP_DO_IMPORT_WORKFLOW = "jsp/admin/plugins/workflow/DoImportWorkflow.jsp";
    private static final String JSP_CONFIRM_IMPORT_WORKFLOW = "jsp/admin/plugins/workflow/ConfirmImportWorkflow.jsp";
    private static final String MARK_TOKEN_IMPORT_WORKFLOW = "token_import_workflow";
    private static final String JSP_DO_REMOVE_TASK = "jsp/admin/plugins/workflow/DoRemoveTask.jsp";
    private static final String JSP_DO_COPY_TASK = "jsp/admin/plugins/workflow/DoCopyTask.jsp";
    private static final String JSP_DO_COPY_STATE = "jsp/admin/plugins/workflow/DoCopyState.jsp";
    private static final String JSP_DO_COPY_ACTION = "jsp/admin/plugins/workflow/DoCopyAction.jsp";
    private static final String JSP_DO_REMOVE_TASK_FROM_REFLEXIVE_ACTION = "jsp/admin/plugins/workflow/DoRemoveTaskFromReflexiveAction.jsp";
    private static final String JSP_MANAGE_WORKFLOW = "jsp/admin/plugins/workflow/ManageWorkflow.jsp";
    private static final String JSP_CREATE_WORKFLOW = "jsp/admin/plugins/workflow/CreateWorkflow.jsp";
    private static final String JSP_CREATE_STATE = "jsp/admin/plugins/workflow/CreateState.jsp";
    private static final String JSP_MODIFY_STATE = "jsp/admin/plugins/workflow/ModifyState.jsp";
    private static final String JSP_CREATE_ACTION = "jsp/admin/plugins/workflow/CreateAction.jsp";

    // templates
    private static final String TEMPLATE_MANAGE_WORKFLOW = "admin/plugins/workflow/manage_workflow.html";
    private static final String TEMPLATE_CREATE_WORKFLOW = "admin/plugins/workflow/create_workflow.html";
    private static final String TEMPLATE_MODIFY_WORKFLOW = "admin/plugins/workflow/modify_workflow.html";
    private static final String TEMPLATE_CREATE_STATE = "admin/plugins/workflow/create_state.html";
    private static final String TEMPLATE_MODIFY_STATE = "admin/plugins/workflow/modify_state.html";
    private static final String TEMPLATE_CREATE_ACTION = "admin/plugins/workflow/create_action.html";
    private static final String TEMPLATE_MODIFY_ACTION = "admin/plugins/workflow/modify_action.html";
    private static final String JSP_GET_CREATE_PREREQUISITE = "jsp/admin/plugins/workflow/prerequisite/GetCreatePrerequisite.jsp";
    private static final String MARK_TOKEN_CREATE_PREREQUISITE = "token_create_prerequisite";
    private static final String TEMPLATE_MODIFY_TASK = "admin/plugins/workflow/modify_task.html";
    private static final String TEMPLATE_MANAGE_ADVANCED_PARAMETERS = "admin/plugins/workflow/manage_advanced_parameters.html";
    private static final String TEMPLATE_MODIFY_REFLEXIVE_ACTION = "admin/plugins/workflow/modify_reflexive_action.html";

    // parameters
    private static final String PARAMETER_IS_ENABLED = "is_enabled";
    private static final String PARAMETER_IS_INITIAL_STATE = "is_initial_state";
    private static final String PARAMETER_IS_REQUIRED_WORKGROUP_ASSIGNED = "is_required_workgroup_assigned";
    private static final String PARAMETER_WORKGROUP = "workgroup";
    private static final String PARAMETER_PAGE_INDEX = "page_index";
    private static final String PARAMETER_NAME = "name";
    private static final String PARAMETER_DESCRIPTION = "description";
    private static final String PARAMETER_CANCEL = "cancel";
    private static final String PARAMETER_ID_WORKFLOW = "id_workflow";
    private static final String PARAMETER_ID_ACTION = "id_action";
    private static final String PARAMETER_ID_STATE = "id_state";
    private static final String PARAMETER_ID_TASK = "id_task";
    private static final String PARAMETER_ID_ICON = "id_icon";
    private static final String PARAMETER_ID_AUTOMATIC = "automatic";
    private static final String PARAMETER_IS_MASS_ACTION = "is_mass_action";
    private static final String PARAMETER_ID_STATE_BEFORE = "id_state_before";
    private static final String PARAMETER_ID_STATE_AFTER = "id_state_after";
    private static final String PARAMETER_ID_ALTERNATIVE_STATE_AFTER = "id_alternative_state_after";
    private static final String PARAMETER_ORDER_ID = "order_id";
    private static final String PARAMETER_ORDER_ACTION_ID = "order_action_id";
    private static final String PARAMETER_ORDER_TASK_ID = "order_task_id";
    private static final String PARAMETER_APPLY = "apply";
    private static final String PARAMETER_TASK_TYPE_KEY = "task_type_key";
    private static final String PARAMETER_SELECT_LINKED_ACTIONS = "select_linked_actions";
    private static final String PARAMETER_UNSELECT_LINKED_ACTIONS = "unselect_linked_actions";
    private static final String PARAMETER_ID_LINKED_ACTION = "id_linked_action";
    private static final String PARAMETER_PANE = "pane";
    private static final String PARAMETER_JSON_FILE = "json_file";
    private static final String PARAMETER_SHOW_TASKS = "show_tasks";

    // properties
    private static final String PROPERTY_MANAGE_WORKFLOW_PAGE_TITLE = "workflow.manage_workflow.page_title";
    private static final String PROPERTY_CREATE_WORKFLOW_PAGE_TITLE = "workflow.create_workflow.page_title";
    private static final String PROPERTY_MODIFY_WORKFLOW_PAGE_TITLE = "workflow.modify_workflow.page_title";
    private static final String PROPERTY_CREATE_STATE_PAGE_TITLE = "workflow.create_state.page_title";
    private static final String PROPERTY_MODIFY_STATE_PAGE_TITLE = "workflow.modify_state.page_title";
    private static final String PROPERTY_CREATE_ACTION_PAGE_TITLE = "workflow.create_action.page_title";
    private static final String PROPERTY_MODIFY_ACTION_PAGE_TITLE = "workflow.modify_action.page_title";
    private static final String PROPERTY_MODIFY_TASK_PAGE_TITLE = "workflow.modify_task.page_title";
    private static final String PROPERTY_ITEM_PER_PAGE = "workflow.itemsPerPage";
    private static final String PROPERTY_COPY_OF_STATE = "workflow.manage_workflow.copy_of_state";
    private static final String PROPERTY_COPY_OF_ACTION = "workflow.manage_workflow.copy_of_action";
    private static final String PROPERTY_ALL = "workflow.manage_workflow.select.all";
    private static final String PROPERTY_YES = "workflow.manage_workflow.select.yes";
    private static final String PROPERTY_NO = "workflow.manage_workflow.select.no";
    private static final String FIELD_WORKFLOW_NAME = "workflow.create_workflow.label_name";
    private static final String FIELD_ACTION_NAME = "workflow.create_action.label_name";
    private static final String FIELD_STATE_NAME = "workflow.create_state.label_name";
    private static final String FIELD_WORKFLOW_DESCRIPTION = "workflow.create_workflow.label_description";
    private static final String FIELD_ACTION_DESCRIPTION = "workflow.create_action.label_description";
    private static final String FIELD_STATE_DESCRIPTION = "workflow.create_state.label_description";
    private static final String FIELD_STATE_BEFORE = "workflow.create_action.label_state_before";
    private static final String FIELD_STATE_AFTER = "workflow.create_action.label_state_after";
    private static final String FIELD_ICON = "workflow.create_action.label_icon";

    // mark
    private static final String MARK_PLUGIN = "plugin";
    private static final String MARK_TOKEN_CHANGE_ORDER_STATE = "token_change_order_state";
    private static final String MARK_TOKEN_CHANGE_ORDER_ACTION = "token_change_order_action";
    private static final String MARK_TOKEN_CHANGE_ORDER_TASK = "token_change_order_task";
    private static final String MARK_TOKEN_UPDATE_TASK_ORDER = "token_update_task_order";
    private static final String MARK_PAGINATOR = "paginator";
    private static final String MARK_USER_WORKGROUP_REF_LIST = "user_workgroup_list";
    private static final String MARK_USER_WORKGROUP_SELECTED = "user_workgroup_selected";
    private static final String MARK_ACTIVE_REF_LIST = "active_list";
    private static final String MARK_ACTIVE_SELECTED = "active_selected";
    private static final String MARK_NB_ITEMS_PER_PAGE = "nb_items_per_page";
    private static final String MARK_STATUS_TOKEN = "status_token";
    private static final String MARK_WORKFLOW_LIST = "workflow_list";
    private static final String MARK_STATE_LIST = "state_list";
    private static final String MARK_ALTERNATIVE_STATE_LIST = "alternative_state_list";
    private static final String MARK_ACTION_LIST = "action_list";
    private static final String MARK_STATE_BEFORE_MAP = "state_before_map";
    private static final String MARK_ICON_LIST = "icon_list";
    private static final String MARK_TASK_TYPE_LIST = "task_type_list";
    private static final String MARK_TASK_LIST = "task_list";
    private static final String MARK_TASK_CONFIG = "task_config";
    private static final String MARK_TASK = "task";
    private static final String MARK_LOCALE = "locale";
    private static final String MARK_WORKFLOW = "workflow";
    private static final String MARK_STATE = "state";
    private static final String MARK_NUMBER_STATE = "number_state";
    private static final String MARK_NUMBER_ACTION = "number_action";
    private static final String MARK_NUMBER_TASK = "number_task";
    private static final String MARK_ACTION = "action";
    private static final String MARK_INITIAL_STATE = "initial_state";
    private static final String MARK_PERMISSION_MANAGE_ADVANCED_PARAMETERS = "permission_manage_advanced_parameters";
    private static final String MARK_DEFAULT_VALUE_WORKGROUP_KEY = "workgroup_key_default_value";
    private static final String MARK_AVAILABLE_LINKED_ACTIONS = "available_linked_actions";
    private static final String MARK_SELECTED_LINKED_ACTIONS = "selected_linked_actions";
    private static final String MARK_DISPLAY_TASKS_FORM = "display_tasks_form";
    private static final String MARK_PANE = "pane";
    private static final String MARK_LIST_PREREQUISITE_TYPE = "list_prerequisite_type";
    private static final String MARK_LIST_PREREQUISITE = "listPrerequisite";
    private static final String MARK_MDGRAPH = "mdgraph";
    private static final String MARK_SHOW_TASKS = "showTasks";
    private static final String MARK_SORT_SEARCH_ATTRIBUTE = "sort_search_attribute";
    private static final String MARK_WARNINGS = "warnings";

    // MESSAGES
    private static final String MESSAGE_ERROR_INVALID_SECURITY_TOKEN = "workflow.message.error.invalidSecurityToken";
    private static final String MESSAGE_MANDATORY_FIELD = "workflow.message.mandatory.field";
    private static final String MESSAGE_ACTION_NOT_LINKABLE = "workflow.message.linked_actions.action_not_linkable";
    private static final String MESSAGE_LINKED_ACTIONS_REFUSED = "workflow.message.linked_actions.refused";
    private static final String MESSAGE_ERROR_CONFIG_NOT_SAVED = "workflow.message.error.config_not_saved";
    private static final String MESSAGE_ERROR_AUTOMATIC_FIELD = "workflow.message.error.automatic.field";
    private static final String MESSAGE_CONFIRM_REMOVE_WORKFLOW = "workflow.message.confirm_remove_workflow";
    private static final String MESSAGE_CONFIRM_REMOVE_STATE = "workflow.message.confirm_remove_state";
    private static final String MESSAGE_CONFIRM_REMOVE_ACTION = "workflow.message.confirm_remove_action";
    private static final String MESSAGE_CONFIRM_REMOVE_TASK = "workflow.message.confirm_remove_task";
    private static final String MESSAGE_CONFIRM_COPY_TASK = "workflow.message.confirm_copy_task";
    private static final String MESSAGE_CONFIRM_COPY_STATE = "workflow.message.confirm_copy_state";
    private static final String MESSAGE_CONFIRM_COPY_ACTION = "workflow.message.confirm_copy_action";
    private static final String MESSAGE_CONFIRM_COPY_WORKFLOW = "workflow.message.confirm_copy_workflow";
    private static final String MESSAGE_INITIAL_STATE_ALREADY_EXIST = "workflow.message.initial_state_already_exist";
    private static final String MESSAGE_CAN_NOT_REMOVE_STATE_ACTIONS_ARE_ASSOCIATE = "workflow.message.can_not_remove_state_actions_are_associate";
    private static final String MESSAGE_CAN_NOT_REMOVE_STATE_TASKS_ARE_ASSOCIATE = "workflow.message.can_not_remove_state_tasks_are_associate";
    private static final String MESSAGE_CAN_NOT_REMOVE_WORKFLOW = "workflow.message.can_not_remove_workflow";
    private static final String MESSAGE_CAN_NOT_REMOVE_TASK = "workflow.message.can_not_remove_task";
    private static final String MESSAGE_CAN_NOT_DISABLE_WORKFLOW = "workflow.message.can_not_disable_workflow";
    private static final String MESSAGE_TASK_IS_NOT_AUTOMATIC = "workflow.message.task_not_automatic";
    private static final String MESSAGE_MASS_ACTION_CANNOT_BE_AUTOMATIC = "workflow.message.mass_action_cannot_be_automatic";
    private static final String MESSAGE_REFLEXIVE_ACTION_NAME = "workflow.reflexive_action.defaultTitle";
    private static final String PANE_STATES = "pane-states";
    private static final String PANE_ACTIONS = "pane-actions";
    private static final String PANE_DEFAULT = PANE_STATES;
    private static final String PANE_GRAPH = "pane-graph";
    private static final String PANE_GENERAL = "pane-general";
    private static final String PANE_TASKS = "pane-tasks";
    private static final String PANE_LINKED_ACTIONS = "pane-linked-actions";
    private static final String SORT_SEARCH_ATTRIBUTE_DEFAULT = "name";

    private static final String LOG_ACTION_NOT_FOUND = "Action not found for ID ";
    private static final String LOG_WORKFLOW_NOT_FOUND = "Workflow not found for ID ";
    private static final String LOG_WORKFLOW_NOT_AUTHORIZED = "The user is not allowed to manage the workflow of ID ";
    
    private static final String ERROR_NO_FILE_SELECTED = "workflow.message.error.no_file_selected";
    private static final String ERROR_COPY_WORKFLOW = "workflow.message.error.copy_workflow";
    private static final String ERROR_IMPORT_INVALID_FILE = "workflow.message.error.import_invalid_file";
    private static final String ERROR_IMPORT_UNKNOWN_TASK_TYPE = "workflow.message.error.import_unknown_task_type";

    // session fields
    private int _nDefaultItemsPerPage = AppPropertiesService.getPropertyInt( PROPERTY_ITEM_PER_PAGE, 50 );
    private String _strCurrentPageIndexWorkflow;
    private int _nItemsPerPageWorkflow;
    private int _nIsEnabled = -1;
    private String _strWorkGroup = AdminWorkgroupService.ALL_GROUPS;
    @Inject
    private IWorkflowService _workflowService;
    @Inject
    private IStateService _stateService;
    @Inject
    private IActionService _actionService;
    @Inject
    private IIconService _iconService;
    @Inject
    private ITaskService _taskService;
    @Inject
    private ITaskFactory _taskFactory;
    @Inject
    private ITaskComponentManager _taskComponentManager;
    @Inject
    private IPrerequisiteManagementService _prerequisiteManagementService;
    @Inject
    private WorkflowJsonService _workflowJsonService;
    private byte[] _importWorkflowFileData;
    private String _strSortedAttributeName = SORT_SEARCH_ATTRIBUTE_DEFAULT;
    private boolean _bIsAscSort = false;

    /*-------------------------------MANAGEMENT  WORKFLOW-----------------------------*/

    /**
     * {@inheritDoc}. Every view and action of the bean is reached through this method (JSP): the workflows designated by the request, directly or
     * through a state, an action or a task, must belong to a workgroup of the user.
     */
    @Override
    public void init( HttpServletRequest request, String strRight ) throws AccessDeniedException
    {
        super.init( request, strRight );

        for ( int nIdWorkflow : getRequestWorkflowIds( request ) )
        {
            Workflow workflow = _workflowService.findByPrimaryKey( nIdWorkflow );

            if ( ( workflow != null ) && !AdminWorkgroupService.isAuthorized( workflow, (User) getUser( ) ) )
            {
                throw new AccessDeniedException( LOG_WORKFLOW_NOT_AUTHORIZED + nIdWorkflow );
            }
        }
    }

    /**
     * Gets the ids of the workflows designated by the request, directly or through a state, an action or a task
     * 
     * @param request
     *            The HTTP request
     * @return the ids of the workflows
     */
    private Set<Integer> getRequestWorkflowIds( HttpServletRequest request )
    {
        Set<Integer> setIdWorkflow = new HashSet<>( );

        for ( int nId : getRequestIds( request, PARAMETER_ID_WORKFLOW ) )
        {
            setIdWorkflow.add( nId );
        }

        for ( String strParameter : new String [ ] { PARAMETER_ID_STATE, PARAMETER_ID_STATE_BEFORE, PARAMETER_ID_STATE_AFTER, PARAMETER_ID_ALTERNATIVE_STATE_AFTER } )
        {
            for ( int nId : getRequestIds( request, strParameter ) )
            {
                State state = _stateService.findByPrimaryKey( nId );

                if ( ( state != null ) && ( state.getWorkflow( ) != null ) )
                {
                    setIdWorkflow.add( state.getWorkflow( ).getId( ) );
                }
            }
        }

        Set<Integer> setIdAction = new HashSet<>( getRequestIds( request, PARAMETER_ID_ACTION ) );

        for ( int nId : getRequestIds( request, PARAMETER_ID_TASK ) )
        {
            ITask task = _taskService.findByPrimaryKey( nId, getLocale( ) );

            if ( ( task != null ) && ( task.getAction( ) != null ) )
            {
                setIdAction.add( task.getAction( ).getId( ) );
            }
        }

        for ( int nId : setIdAction )
        {
            Action action = _actionService.findByPrimaryKey( nId );

            if ( ( action != null ) && ( action.getWorkflow( ) != null ) )
            {
                setIdWorkflow.add( action.getWorkflow( ).getId( ) );
            }
        }

        return setIdWorkflow;
    }

    /**
     * Gets the numeric values of a parameter of the request
     * 
     * @param request
     *            The HTTP request
     * @param strParameter
     *            The parameter name
     * @return the numeric values
     */
    private static List<Integer> getRequestIds( HttpServletRequest request, String strParameter )
    {
        List<Integer> listIds = new ArrayList<>( );
        String [ ] values = request.getParameterValues( strParameter );

        if ( values != null )
        {
            for ( String strValue : values )
            {
                // read as the views and actions read it (Integer.parseInt also accepts the digits of other scripts, e.g. U+0665): a value they
                // use is never skipped by the workgroup check
                int nId;

                try
                {
                    nId = Integer.parseInt( strValue );
                }
                catch( NumberFormatException e )
                {
                    nId = -1;
                }

                if ( nId > 0 )
                {
                    listIds.add( nId );
                }
            }
        }

        return listIds;
    }

    /**
     * Return management page of plugin workflow
     * 
     * @param request
     *            The Http request
     * @return Html management page of plugin workflow
     */
    public String getManageWorkflow( HttpServletRequest request )
    {
        setPageTitleProperty( WorkflowUtils.EMPTY_STRING );

        String strWorkGroup = request.getParameter( PARAMETER_WORKGROUP );
        String strIsEnabled = request.getParameter( PARAMETER_IS_ENABLED );
        _strCurrentPageIndexWorkflow = AbstractPaginator.getPageIndex( request, AbstractPaginator.PARAMETER_PAGE_INDEX, _strCurrentPageIndexWorkflow );
        _nItemsPerPageWorkflow = AbstractPaginator.getItemsPerPage( request, AbstractPaginator.PARAMETER_ITEMS_PER_PAGE, _nItemsPerPageWorkflow,
                _nDefaultItemsPerPage );

        if ( ( strIsEnabled != null ) && !strIsEnabled.equals( WorkflowUtils.EMPTY_STRING ) )
        {
            _nIsEnabled = WorkflowUtils.convertStringToInt( strIsEnabled );
        }

        if ( ( strWorkGroup != null ) && !strWorkGroup.equals( WorkflowUtils.EMPTY_STRING ) )
        {
            _strWorkGroup = strWorkGroup;
        }

        // build Filter
        WorkflowFilter filter = new WorkflowFilter( );
        filter.setIsEnabled( _nIsEnabled );
        filter.setWorkGroup( _strWorkGroup );

        List<Workflow> listWorkflow = _workflowService.getListWorkflowsByFilter( filter );
        listWorkflow = (List<Workflow>) AdminWorkgroupService.getAuthorizedCollection( listWorkflow, (User) getUser( ) );

        // SORT
        String strSortedAttributeName = request.getParameter( Parameters.SORTED_ATTRIBUTE_NAME );
        String strAscSort = null;

        if ( strSortedAttributeName != null )
        {
            _strSortedAttributeName = strSortedAttributeName;
            strAscSort = request.getParameter( Parameters.SORTED_ASC );
            _bIsAscSort = Boolean.parseBoolean( strAscSort );
        }

        Collections.sort( listWorkflow, new AttributeComparator( _strSortedAttributeName, _bIsAscSort ) );

        LocalizedPaginator<Workflow> paginator = new LocalizedPaginator<>( listWorkflow, _nItemsPerPageWorkflow, getJspManageWorkflow( request ),
                PARAMETER_PAGE_INDEX, _strCurrentPageIndexWorkflow, getLocale( ) );

        boolean bPermissionAdvancedParameter = RBACService.isAuthorized( Action.RESOURCE_TYPE, RBAC.WILDCARD_RESOURCES_ID,
                ActionResourceIdService.PERMISSION_MANAGE_ADVANCED_PARAMETERS, (User) getUser( ) );

        Map<String, Object> model = new HashMap<>( );

        model.put( MARK_SORT_SEARCH_ATTRIBUTE, _strSortedAttributeName );
        model.put( MARK_PAGINATOR, paginator );
        model.put( MARK_NB_ITEMS_PER_PAGE, WorkflowUtils.EMPTY_STRING + _nItemsPerPageWorkflow );
        model.put( MARK_USER_WORKGROUP_REF_LIST, AdminWorkgroupService.getUserWorkgroups( getUser( ), getLocale( ) ) );
        model.put( MARK_USER_WORKGROUP_SELECTED, _strWorkGroup );
        model.put( MARK_ACTIVE_REF_LIST, getRefListActive( getLocale( ) ) );
        model.put( MARK_ACTIVE_SELECTED, _nIsEnabled );
        model.put( MARK_WORKFLOW_LIST, paginator.getPageItems( ) );
        model.put( MARK_PERMISSION_MANAGE_ADVANCED_PARAMETERS, bPermissionAdvancedParameter );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) );
        model.put( MARK_TOKEN_IMPORT_WORKFLOW, SecurityTokenService.getInstance( ).getToken( request, JSP_CONFIRM_IMPORT_WORKFLOW ) );

        setPageTitleProperty( PROPERTY_MANAGE_WORKFLOW_PAGE_TITLE );

        HtmlTemplate templateList = AppTemplateService.getTemplate( TEMPLATE_MANAGE_WORKFLOW, getLocale( ), model );

        return getAdminPage( templateList.getHtml( ) );
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getCreateWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        AdminUser adminUser = getUser( );
        Locale locale = getLocale( );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_USER_WORKGROUP_REF_LIST, AdminWorkgroupService.getUserWorkgroups( adminUser, locale ) );
        model.put( MARK_DEFAULT_VALUE_WORKGROUP_KEY, AdminWorkgroupService.ALL_GROUPS );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_CREATE_WORKFLOW ) );
        setPageTitleProperty( PROPERTY_CREATE_WORKFLOW_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_WORKFLOW, locale, model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Perform the workflow creation
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doCreateWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_CREATE_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        if ( ( request.getParameter( PARAMETER_CANCEL ) == null ) )
        {
            Workflow workflow = new Workflow( );
            String strError = getWorkflowData( request, workflow, AppPathService.getBaseUrl( request ) + JSP_CREATE_WORKFLOW );

            if ( strError != null )
            {
                return strError;
            }

            workflow.setUid( UUID.randomUUID( ).toString( ) );
            workflow.setCreationDate( WorkflowUtils.getCurrentTimestamp( ) );
            _workflowService.create( workflow );
            logAdminAction( AccessLoggerConstants.EVENT_TYPE_CREATE, "workflow.createWorkflow", Map.of( "id_workflow", workflow.getId( ) ) );
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getModifyWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        AdminUser adminUser = getUser( );
        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        String strPane = request.getParameter( PARAMETER_PANE );
        String strShowTasks = request.getParameter( PARAMETER_SHOW_TASKS );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = null;

        if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
        {
            workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        }

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        if ( strPane == null )
        {
            strPane = PANE_DEFAULT;
        }

        StateFilter stateFilter = new StateFilter( );
        stateFilter.setIdWorkflow( nIdWorkflow );

        // States
        List<State> listState = _stateService.getListStateByFilter( stateFilter );

        // get feflexive actions (associated with states)
        for ( State state : listState )
        {
        	List<Action> listReflexiveAction = getAutomaticReflexiveActionsFromState( state.getId( ) ) ;
        	state.setAllActions( listReflexiveAction );
        	
        	if ( strShowTasks != null ) 
        	{
        	    for ( Action action : listReflexiveAction )
        	    {
                        List<ITask> listTasks = _taskService.getListTaskByIdAction( action.getId( ), getLocale( ) );               
                        action.setAllTasks( listTasks );
                    }
                }
        }
                
        
        // Classic actions
        ActionFilter actionFilter = new ActionFilter( );
        actionFilter.setAutomaticReflexiveAction( false );
        actionFilter.setIdWorkflow( nIdWorkflow );

        List<Action> listAction = _actionService.getListActionByFilter( actionFilter );

        for ( Action action : listAction )
        {
            action.setStateAfter( _stateService.findByPrimaryKey( action.getStateAfter( ).getId( ) ) );
            if ( strShowTasks != null )
            {
                List<ITask> listTasks = _taskService.getListTaskByIdAction( action.getId( ), getLocale( ) );               
                action.setAllTasks( listTasks );
            }
        }

        ErrorMessage warningLoop = WorkflowCycleUtils.detectCycle( listState, listAction, getLocale());
        List<ErrorMessage> listWarning = new ArrayList<>();
        if(warningLoop!=null)
        {
            listWarning.add(warningLoop);
        }

        workflow.setAllActions( listAction );
        workflow.setAllStates( listState );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_USER_WORKGROUP_REF_LIST, AdminWorkgroupService.getUserWorkgroups( adminUser, getLocale( ) ) );
        model.put( MARK_WORKFLOW, workflow );
        model.put( MARK_STATE_LIST, listState );
        model.put( MARK_ACTION_LIST, listAction );
        model.put( MARK_NUMBER_STATE, listState.size( ) );
        model.put( MARK_NUMBER_ACTION, listAction.size( ) );
        model.put( MARK_PANE, strPane );
        model.put( MARK_WARNINGS, listWarning );

        Map<String,String> mapStateBeforeName = new HashMap<>( );
        for (Action actionBefore : listAction )
        {
        	for (Integer nStateBefore : actionBefore.getListIdStateBefore( ) )
        	{
        		mapStateBeforeName.put(String.valueOf(nStateBefore), _stateService.findByPrimaryKey( nStateBefore ).getName( ) );
        	}
        }
        
        model.put(MARK_STATE_BEFORE_MAP, mapStateBeforeName);
        
        if ( strShowTasks != null )
        {
            model.put( MARK_SHOW_TASKS, "true" );
        }
        if ( PANE_GRAPH.equals( strPane ) )
        {
            model.put( MARK_MDGRAPH, WorkflowGraphExportService.generate( workflow, AppPathService.getBaseUrl( request ), strShowTasks != null ) );
        }
        // Add CSRF Token
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_MODIFY_WORKFLOW ) );
        model.put( MARK_TOKEN_CHANGE_ORDER_STATE, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_CHANGE_ORDER_STATE ) );
        // the initialisation of the order of the states and of the actions, offered by the buttons of the tabs
        model.put( MARK_TOKEN_UPDATE_STATE_ORDER, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_UPDATE_STATE_ORDER ) );
        model.put( MARK_TOKEN_UPDATE_ACTION_ORDER, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_UPDATE_ACTION_ORDER ) );
        model.put( MARK_TOKEN_CHANGE_ORDER_ACTION, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_CHANGE_ORDER_ACTION ) );
        model.put( MARK_STATUS_TOKEN, SecurityTokenService.getInstance( ).getToken( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) );

        setPageTitleProperty( PROPERTY_MODIFY_WORKFLOW_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_WORKFLOW, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Perform the workflow modification
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doModifyWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        if ( request.getParameter( PARAMETER_CANCEL ) == null )
        {
            String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
            int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
            Workflow workflow = null;

            if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
            {
                workflow = _workflowService.findByPrimaryKey( nIdWorkflow );

                if ( ( workflow == null ) )
                {
                    throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
                }

                String strError = getWorkflowData( request, workflow, getJspModifyWorkflow( request, nIdWorkflow ) );

                if ( strError != null )
                {
                    return strError;
                }

                _workflowService.update( workflow );
                logAdminAction( AccessLoggerConstants.EVENT_TYPE_MODIFY, "workflow.modifyWorkflow", Map.of( "id_workflow", nIdWorkflow ) );

                if ( request.getParameter( PARAMETER_APPLY ) != null )
                {
                    return getJspModifyWorkflow( request, nIdWorkflow );
                }
            }
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Gets the confirmation page of remove all Directory Record
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of delete all Directory Record
     */
    public String getConfirmRemoveWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );

        UrlItem url = new UrlItem( JSP_DO_REMOVE_WORKFLOW );
        url.addParameter( PARAMETER_ID_WORKFLOW, strIdWorkflow );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_REMOVE_WORKFLOW ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_WORKFLOW, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doRemoveWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_REMOVE_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );

        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );

        ArrayList<String> listErrors = new ArrayList<>( );

        if ( !WorkflowRemovalListenerService.getService( ).checkForRemoval( strIdWorkflow, listErrors, getLocale( ) ) )
        {
            MessageHtml cause = AdminMessageService.getFormattedList( listErrors, getLocale( ) );
            Object [ ] args = {
                    cause
            };

            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_REMOVE_WORKFLOW, args, AdminMessage.TYPE_STOP,
                    getJspManageWorkflow( request ) );
        }

        _workflowService.remove( nIdWorkflow );
        logAdminAction( AccessLoggerConstants.EVENT_TYPE_DELETE, "workflow.removeWorkflow", Map.of( "id_workflow", nIdWorkflow ) );

        return getJspManageWorkflow( request );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doEnableWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = _workflowService.findByPrimaryKey( nIdWorkflow );

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        workflow.setEnabled( true );
        _workflowService.update( workflow );
        logAdminAction( AccessLoggerConstants.EVENT_TYPE_MODIFY, "workflow.enableWorkflow", Map.of( "id_workflow", nIdWorkflow ) );

        return getJspAfterStatusChange( request, nIdWorkflow );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doDisableWorkflow( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        ArrayList<String> listErrors = new ArrayList<>( );

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        if ( !WorkflowRemovalListenerService.getService( ).checkForRemoval( strIdWorkflow, listErrors, getLocale( ) ) )
        {
            MessageHtml cause = AdminMessageService.getFormattedList( listErrors, getLocale( ) );
            Object [ ] args = {
                    cause
            };

            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_DISABLE_WORKFLOW, args, AdminMessage.TYPE_STOP,
                    getJspManageWorkflow( request ) );
        }

        workflow.setEnabled( false );
        _workflowService.update( workflow );
        logAdminAction( AccessLoggerConstants.EVENT_TYPE_MODIFY, "workflow.disableWorkflow", Map.of( "id_workflow", nIdWorkflow ) );

        return getJspAfterStatusChange( request, nIdWorkflow );
    }

    /**
     * set the data of the workflow in the workflow object
     * 
     * @param request
     *            The HTTP request
     * @param workflow
     *            the workflow object
     * @param strReturnUrl
     *            the URL of the screen of the form, opened by the button of an error message when there is no page to go back to
     * @return null if no error appear
     */
    private String getWorkflowData( HttpServletRequest request, Workflow workflow, String strReturnUrl )
    {
        String strName = request.getParameter( PARAMETER_NAME );
        String strDescription = request.getParameter( PARAMETER_DESCRIPTION );

        String strWorkgroup = request.getParameter( PARAMETER_WORKGROUP );
        String strFieldError = WorkflowUtils.EMPTY_STRING;

        if ( ( strName == null ) || strName.trim( ).equals( WorkflowUtils.EMPTY_STRING ) )
        {
            strFieldError = FIELD_WORKFLOW_NAME;
        }
        else
            if ( ( strDescription == null ) || strDescription.trim( ).equals( WorkflowUtils.EMPTY_STRING ) )
            {
                strFieldError = FIELD_WORKFLOW_DESCRIPTION;
            }

        if ( !strFieldError.equals( WorkflowUtils.EMPTY_STRING ) )
        {
            Object [ ] tabRequiredFields = {
                    I18nService.getLocalizedString( strFieldError, getLocale( ) )
            };

            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_MANDATORY_FIELD, tabRequiredFields, AdminMessage.TYPE_STOP, strReturnUrl );
        }

        workflow.setName( strName );
        workflow.setDescription( strDescription );
        workflow.setWorkgroup( strWorkgroup );

        return null;
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getCreateState( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = null;

        if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
        {
            workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        }

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        List<Icon> listIcon = _iconService.getListIcons( );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_WORKFLOW, workflow );
        model.put( MARK_INITIAL_STATE, _stateService.getInitialState( nIdWorkflow ) != null );
        model.put( MARK_ICON_LIST, listIcon );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_CREATE_STATE ) );
        setPageTitleProperty( PROPERTY_CREATE_STATE_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_STATE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Perform the workflow creation
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doCreateState( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_CREATE_STATE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );

        if ( ( request.getParameter( PARAMETER_CANCEL ) == null ) )
        {
            Workflow workflow = null;

            if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
            {
                workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
            }

            if ( workflow == null )
            {
                throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
            }

            State state = new State( );
            state.setUid( UUID.randomUUID( ).toString( ) );
            state.setWorkflow( workflow );

            String strError = getStateData( request, state, getJspCreateState( request, nIdWorkflow ) );

            if ( strError != null )
            {
                return strError;
            }

            if ( Boolean.TRUE.equals( state.isInitialState( ) ) )
            {
                // test if initial test already exist
                State stateInitial = _stateService.getInitialState( nIdWorkflow );

                if ( stateInitial != null )
                {
                    Object [ ] tabInitialState = {
                            stateInitial.getName( )
                    };

                    return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_INITIAL_STATE_ALREADY_EXIST, tabInitialState, AdminMessage.TYPE_STOP,
                            getJspCreateState( request, nIdWorkflow ) );
                }
            }

            // get the maximum order number in this workflow and set max+1
            int nMaximumOrder = _stateService.findMaximumOrderByWorkflowId( nIdWorkflow );
            state.setOrder( nMaximumOrder + 1 );

            _stateService.create( state );
        }

        return getJspModifyWorkflow( request, nIdWorkflow );
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getModifyState( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        int nIdState = WorkflowUtils.convertStringToInt( strIdState );
        State state = null;

        if ( nIdState != WorkflowUtils.CONSTANT_ID_NULL )
        {
            state = _stateService.findByPrimaryKey( nIdState );
        }

        if ( state == null )
        {
            throw new AccessDeniedException( "State not found for ID " + nIdState );
        }

        List<Icon> listIcon = _iconService.getListIcons( );
        
        if( state.getUid() == null ) {
        	state.setUid( UUID.randomUUID( ).toString( ) );
        }

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_STATE, state );
        model.put( MARK_WORKFLOW, _workflowService.findByPrimaryKey( state.getWorkflow( ).getId( ) ) );
        model.put( MARK_ICON_LIST, listIcon );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_MODIFY_STATE ) );

        setPageTitleProperty( PROPERTY_MODIFY_STATE_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_STATE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Perform the workflow modification
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doModifyState( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_STATE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        int nIdState = WorkflowUtils.convertStringToInt( strIdState );
        State state = null;

        if ( nIdState != WorkflowUtils.CONSTANT_ID_NULL )
        {
            state = _stateService.findByPrimaryKey( nIdState );
        }

        if ( state == null )
        {
            throw new AccessDeniedException( "State not found for ID " + nIdState );
        }

        if ( request.getParameter( PARAMETER_CANCEL ) == null )
        {
            boolean isInitialTestStore = state.isInitialState( );
            String strError = getStateData( request, state, getJspModifyState( request, nIdState ) );

            if ( strError != null )
            {
                return strError;
            }

            if ( !isInitialTestStore && Boolean.TRUE.equals( state.isInitialState( ) ) )
            {
                // test if initial test already exist
                StateFilter filter = new StateFilter( );
                filter.setIdWorkflow( state.getWorkflow( ).getId( ) );
                filter.setIsInitialState( StateFilter.FILTER_TRUE );

                List<State> listState = _stateService.getListStateByFilter( filter );

                if ( CollectionUtils.isNotEmpty( listState ) )
                {
                    Object [ ] tabInitialState = {
                            listState.get( 0 ).getName( )
                    };

                    return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_INITIAL_STATE_ALREADY_EXIST, tabInitialState, AdminMessage.TYPE_STOP,
                            getJspModifyState( request, nIdState ) );
                }
            }

            _stateService.update( state );
        }

        return getJspModifyWorkflow( request, state.getWorkflow( ).getId( ) );
    }

    /**
     * Gets the confirmation page of remove all Directory Record
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of delete all Directory Record
     */
    public String getConfirmRemoveState( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        int nIdState = WorkflowUtils.convertStringToInt( strIdState );

        ActionFilter filter = new ActionFilter( );
        filter.setIdStateBefore( nIdState );
        filter.setAutomaticReflexiveAction( false );

        List<Action> listActionStateBefore = _actionService.getListActionByFilter( filter );
        filter.setIdStateBefore( ActionFilter.ALL_INT );
        filter.setIdStateAfter( nIdState );

        List<Action> listActionStateAfter = _actionService.getListActionByFilter( filter );

        if ( CollectionUtils.isNotEmpty( listActionStateBefore ) || CollectionUtils.isNotEmpty( listActionStateAfter )
                || isAlternativeStateOfAnAction( nIdState ) )
        {
            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_REMOVE_STATE_ACTIONS_ARE_ASSOCIATE, AdminMessage.TYPE_STOP,
                    getJspStatesOfWorkflow( request, nIdState ) );
        }

        UrlItem url = new UrlItem( JSP_DO_REMOVE_STATE );
        url.addParameter( PARAMETER_ID_STATE, strIdState );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_REMOVE_STATE ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_STATE, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Tells if a state is the alternative state after of an action of its workflow (state reached by the "No" of the choice task)
     * 
     * @param nIdState
     *            the state id
     * @return true if an action of the workflow leads to this state as alternative state
     */
    private boolean isAlternativeStateOfAnAction( int nIdState )
    {
        State state = _stateService.findByPrimaryKey( nIdState );

        if ( state == null || state.getWorkflow( ) == null )
        {
            return false;
        }

        ActionFilter filter = new ActionFilter( );
        filter.setIdWorkflow( state.getWorkflow( ).getId( ) );

        return _actionService.getListActionByFilter( filter ).stream( )
                .anyMatch( action -> action.getAlternativeStateAfter( ) != null && action.getAlternativeStateAfter( ).getId( ) == nIdState );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doRemoveState( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_REMOVE_STATE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        int nIdState = WorkflowUtils.convertStringToInt( strIdState );

        ActionFilter filter = new ActionFilter( );
        filter.setAutomaticReflexiveAction( false );
        filter.setIdStateBefore( nIdState );

        List<Action> listActionStateBefore = _actionService.getListActionByFilter( filter );
        filter.setIdStateBefore( ActionFilter.ALL_INT );
        filter.setIdStateAfter( nIdState );

        List<Action> listActionStateAfter = _actionService.getListActionByFilter( filter );

        if ( CollectionUtils.isNotEmpty( listActionStateBefore ) || CollectionUtils.isNotEmpty( listActionStateAfter )
                || isAlternativeStateOfAnAction( nIdState ) )
        {
            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_REMOVE_STATE_ACTIONS_ARE_ASSOCIATE, AdminMessage.TYPE_STOP,
                    getJspStatesOfWorkflow( request, nIdState ) );
        }

        State state = _stateService.findByPrimaryKey( nIdState );

        if ( state != null )
        {
            List<Action> listActions = getAutomaticReflexiveActionsFromState( nIdState );

            if ( CollectionUtils.isNotEmpty( listActions ) )
            {
                for ( Action action : listActions )
                {
                    List<ITask> listTasksFound = _taskService.getListTaskByIdAction( action.getId( ), getLocale( ) );

                    if ( CollectionUtils.isNotEmpty( listTasksFound ) )
                    {
                        return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_REMOVE_STATE_TASKS_ARE_ASSOCIATE, AdminMessage.TYPE_STOP,
                                getJspModifyWorkflow( request, state.getWorkflow( ).getId( ), PANE_STATES ) );
                    }
                }
            }

            _stateService.remove( nIdState );
            _stateService.decrementOrderByOne( state.getOrder( ), state.getWorkflow( ).getId( ) );

            return getJspModifyWorkflow( request, state.getWorkflow( ).getId( ) );
        }

        return getJspManageWorkflow( request );
    }

    /**
     * set the data of the state in the state object
     * 
     * @param request
     *            The HTTP request
     * @param state
     *            the state object
     * @param strReturnUrl
     *            the URL of the screen of the form, opened by the button of an error message when there is no page to go back to
     * @return null if no error appear
     */
    private String getStateData( HttpServletRequest request, State state, String strReturnUrl )
    {
        String strName = request.getParameter( PARAMETER_NAME );
        String strDescription = request.getParameter( PARAMETER_DESCRIPTION );
        String strIsInitialState = request.getParameter( PARAMETER_IS_INITIAL_STATE );
        String strIsRequiredWorkgroupAssigned = request.getParameter( PARAMETER_IS_REQUIRED_WORKGROUP_ASSIGNED );
        String strIdIcon = request.getParameter( PARAMETER_ID_ICON );

        String strFieldError = WorkflowUtils.EMPTY_STRING;

        if ( ( strName == null ) || strName.trim( ).equals( WorkflowUtils.EMPTY_STRING ) )
        {
            strFieldError = FIELD_STATE_NAME;
        }
        else
            if ( ( strDescription == null ) || strDescription.trim( ).equals( WorkflowUtils.EMPTY_STRING ) )
            {
                strFieldError = FIELD_STATE_DESCRIPTION;
            }

        if ( !strFieldError.equals( WorkflowUtils.EMPTY_STRING ) )
        {
            Object [ ] tabRequiredFields = {
                    I18nService.getLocalizedString( strFieldError, getLocale( ) )
            };

            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_MANDATORY_FIELD, tabRequiredFields, AdminMessage.TYPE_STOP, strReturnUrl );
        }

        int nIdIcon = WorkflowUtils.convertStringToInt( strIdIcon );

        state.setName( strName );
        state.setDescription( strDescription );
        state.setInitialState( strIsInitialState != null );
        state.setRequiredWorkgroupAssigned( strIsRequiredWorkgroupAssigned != null );

        Icon icon = new Icon( );
        icon.setId( nIdIcon );
        state.setIcon( icon );

        return null;
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getCreateAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = null;

        if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
        {
            workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        }

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        Map<String, Object> model = new HashMap<>( );

        StateFilter filter = new StateFilter( );
        filter.setIdWorkflow( nIdWorkflow );

        List<State> listState = _stateService.getListStateByFilter( filter );
        List<Icon> listIcon = _iconService.getListIcons( );

        model.put( MARK_WORKFLOW, workflow );
        model.put( MARK_STATE_LIST, WorkflowUtils.getRefList( listState, false, getLocale( ) ) );
        model.put( MARK_ALTERNATIVE_STATE_LIST, WorkflowUtils.getRefList( listState, true, getLocale( ) ) );
        model.put( MARK_ICON_LIST, listIcon );
        model.put( MARK_AVAILABLE_LINKED_ACTIONS, getAvailableActionsToLink( WorkflowUtils.CONSTANT_ID_NULL, nIdWorkflow ) );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_CREATE_ACTION ) );

        setPageTitleProperty( PROPERTY_CREATE_ACTION_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_ACTION, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Perform the workflow creation
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doCreateAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );

        if ( ( request.getParameter( PARAMETER_CANCEL ) == null ) )
        {
            Workflow workflow = null;

            if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
            {
                workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
            }

            if ( workflow == null )
            {
                throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
            }

            Action action = new Action( );
            action.setUid( UUID.randomUUID( ).toString( ) );
            action.setWorkflow( workflow );

            String strError = getActionData( request, action, getJspCreateAction( request, nIdWorkflow ) );

            if ( strError != null )
            {
                return strError;
            }

            if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_CREATE_ACTION ) )
            {
                throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
            }

            // get the maximum order number in this workflow and set max+1
            int nMaximumOrder = _actionService.findMaximumOrderByWorkflowId( nIdWorkflow );
            action.setOrder( nMaximumOrder + 1 );

            _actionService.create( action );

            if ( request.getParameter( PARAMETER_APPLY ) != null )
            {
                return getJspModifyAction( request, action.getId( ) );
            }
        }

        return getJspModifyWorkflow( request, nIdWorkflow, PANE_ACTIONS );
    }

    /**
     * set the data of the action in the action object
     * 
     * @param request
     *            The HTTP request
     * @param action
     *            the action object
     * @param strReturnUrl
     *            the URL of the screen of the form, opened by the button of an error message when there is no page to go back to
     * @return null if no error appear
     */
    private String getActionData( HttpServletRequest request, Action action, String strReturnUrl )
    {
        String strName = request.getParameter( PARAMETER_NAME );
        String strDescription = request.getParameter( PARAMETER_DESCRIPTION );
        String[] strTableIdStateBefore = request.getParameterValues(PARAMETER_ID_STATE_BEFORE);
        String strIdStateAfter = request.getParameter( PARAMETER_ID_STATE_AFTER );
        String strIdAlternativeStateAfter = request.getParameter( PARAMETER_ID_ALTERNATIVE_STATE_AFTER );
        String strIdIcon = request.getParameter( PARAMETER_ID_ICON );
        String strAutomatic = request.getParameter( PARAMETER_ID_AUTOMATIC );
        String strIsMassAction = request.getParameter( PARAMETER_IS_MASS_ACTION );

        int nIdStateAfter = WorkflowUtils.convertStringToInt( strIdStateAfter );
        int nIdAlternativeStateAfter = WorkflowUtils.convertStringToInt( strIdAlternativeStateAfter );
        int nIdIcon = WorkflowUtils.convertStringToInt( strIdIcon );
        List<String> lstStrTableIdStateBefore = WorkflowUtils.convertStringArrayToList(strTableIdStateBefore); 
        boolean bIsAutomatic = strAutomatic != null;
        boolean bIsMassAction = strIsMassAction != null;

        String strFieldError = StringUtils.EMPTY;

        if ( StringUtils.isBlank( strName ) )
        {
            strFieldError = FIELD_ACTION_NAME;
        }
        else
            if ( StringUtils.isBlank( strDescription ) )
            {
                strFieldError = FIELD_ACTION_DESCRIPTION;
            }
            else
            	if ( lstStrTableIdStateBefore.isEmpty( ) )
                {
                    strFieldError = FIELD_STATE_BEFORE;
                }
                else
                    if ( nIdStateAfter == WorkflowUtils.CONSTANT_ID_NULL )
                    {
                        strFieldError = FIELD_STATE_AFTER;
                    }
                    else
                        if ( nIdIcon == WorkflowUtils.CONSTANT_ID_NULL )
                        {
                            strFieldError = FIELD_ICON;
                        }
                        else
                        	if ( bIsAutomatic && ( lstStrTableIdStateBefore.stream( ).anyMatch( x -> WorkflowUtils.convertStringToInt( x ) ==  nIdStateAfter ) ) )
                            {
                                Object [ ] tabRequiredFields = {
                                        I18nService.getLocalizedString( FIELD_STATE_BEFORE, getLocale( ) ),
                                        I18nService.getLocalizedString( FIELD_STATE_AFTER, getLocale( ) ),
                                };

                                return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_ERROR_AUTOMATIC_FIELD, tabRequiredFields, AdminMessage.TYPE_STOP, strReturnUrl );
                            }
                            else
                                if ( bIsAutomatic && bIsMassAction )
                                {
                                    return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_MASS_ACTION_CANNOT_BE_AUTOMATIC, AdminMessage.TYPE_STOP, strReturnUrl );
                                }

        if ( StringUtils.isNotBlank( strFieldError ) )
        {
            Object [ ] tabRequiredFields = {
                    I18nService.getLocalizedString( strFieldError, getLocale( ) )
            };

            return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_MANDATORY_FIELD, tabRequiredFields, AdminMessage.TYPE_STOP, strReturnUrl );
        }

        if ( bIsAutomatic )
        {
            for ( ITask task : _taskService.getListTaskByIdAction( action.getId( ), getLocale( ) ) )
            {
                if ( !task.getTaskType( ).isTaskForAutomaticAction( ) )
                {
                    return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_TASK_IS_NOT_AUTOMATIC, AdminMessage.TYPE_STOP, strReturnUrl );
                }
            }
        }

        action.setName( strName );
        action.setDescription( strDescription );
        
        List<Integer> listIdStateBefore = new ArrayList<>();
        for (String strStateBefore : lstStrTableIdStateBefore)
        {
        	int nIdStateBeforeList = WorkflowUtils.convertStringToInt( strStateBefore );
        	listIdStateBefore.add( nIdStateBeforeList );
        }
        action.setListIdStateBefore(listIdStateBefore);

        State stateAfter = new State( );
        stateAfter.setId( nIdStateAfter );
        action.setStateAfter( stateAfter );
        
        State alternativeStateAfter = new State( );
        alternativeStateAfter.setId( nIdAlternativeStateAfter );
        action.setAlternativeStateAfter( alternativeStateAfter );

        Icon icon = new Icon( );
        icon.setId( nIdIcon );
        action.setIcon( icon );

        action.setAutomaticState( bIsAutomatic );
        action.setMassAction( bIsMassAction );

        action.setListIdsLinkedAction( getSelectedLinkedActions( action, request ) );

        return null;
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getModifyAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );
        Action action = null;

        if ( nIdAction != WorkflowUtils.CONSTANT_ID_NULL )
        {
            action = _actionService.findByPrimaryKey( nIdAction );
        }

        if ( action == null )
        {
            throw new AccessDeniedException( LOG_ACTION_NOT_FOUND + nIdAction );
        }

        StateFilter filter = new StateFilter( );
        filter.setIdWorkflow( action.getWorkflow( ).getId( ) );

        List<State> listState = _stateService.getListStateByFilter( filter );
        List<Icon> listIcon = _iconService.getListIcons( );

        ReferenceList refListTaskType = new ReferenceList( );
        Collection<ITaskType> taskTypeList = _taskFactory.getAllTaskTypes( );

        List<PrerequisiteDTO> listPrerequisiteDTO = null;
        List<Prerequisite> listPrerequisite = _prerequisiteManagementService.getListPrerequisite( action.getId( ) );
        if ( CollectionUtils.isNotEmpty( listPrerequisite ) )
        {
            listPrerequisiteDTO = new ArrayList<>( listPrerequisite.size( ) );

            for ( Prerequisite prerequisite : listPrerequisite )
            {
                IAutomaticActionPrerequisiteService prerequisiteService = _prerequisiteManagementService
                        .getPrerequisiteService( prerequisite.getPrerequisiteType( ) );
                PrerequisiteDTO dto = new PrerequisiteDTO( prerequisite, prerequisiteService.getTitleI18nKey( ), prerequisiteService.hasConfiguration( ) );
                listPrerequisiteDTO.add( dto );
            }
        }

        if ( action.isAutomaticState( ) )
        {
            for ( ITaskType taskType : taskTypeList )
            {
                if ( _taskFactory.newTask( taskType.getKey( ), getLocale( ) ).getTaskType( ).isTaskForAutomaticAction( ) )
                {
                    refListTaskType.addItem( taskType.getKey( ), I18nService.getLocalizedString( taskType.getTitleI18nKey( ), getLocale( ) ) );
                }
            }
        }
        else
        {
            refListTaskType = ReferenceList.convert( _workflowService.getMapTaskTypes( getLocale( ) ) );
        }

        setPageTitleProperty( PROPERTY_MODIFY_ACTION_PAGE_TITLE );

        List<ITask> taskList = _taskService.getListTaskByIdAction( nIdAction, getLocale( ) );

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_ACTION, action );
        model.put( MARK_WORKFLOW, _workflowService.findByPrimaryKey( action.getWorkflow( ).getId( ) ) );
        model.put( MARK_STATE_LIST, WorkflowUtils.getRefList( listState, false, getLocale( ) ) );
        model.put( MARK_ALTERNATIVE_STATE_LIST, WorkflowUtils.getRefList( listState, true, getLocale( ) ) );
        model.put( MARK_TASK_TYPE_LIST, refListTaskType );
        model.put( MARK_TASK_LIST, taskList );
        model.put( MARK_NUMBER_TASK, taskList.size( ) );
        model.put( MARK_ICON_LIST, listIcon );
        model.put( MARK_PLUGIN, getPlugin( ) );
        model.put( MARK_LOCALE, getLocale( ) );
        model.put( MARK_LIST_PREREQUISITE, listPrerequisiteDTO );
        model.put( MARK_LIST_PREREQUISITE_TYPE, getPrerequisiteServiceRefList( getLocale( ) ) );

        String strPane = request.getParameter( PARAMETER_PANE );
        model.put( MARK_PANE, StringUtils.isNotBlank( strPane ) ? strPane : PANE_GENERAL );

        if ( PANE_LINKED_ACTIONS.equals( strPane ) )
        {
            boolean bDisplayTasksForm = _workflowService.isDisplayTasksForm( nIdAction, getLocale( ) );
            model.put( MARK_DISPLAY_TASKS_FORM, bDisplayTasksForm );

            // The action can be linked only it has no task that requires a form
            if ( !bDisplayTasksForm )
            {
                model.put( MARK_AVAILABLE_LINKED_ACTIONS, getAvailableActionsToLink( nIdAction, action.getWorkflow( ).getId( ) ) );
                model.put( MARK_SELECTED_LINKED_ACTIONS, getLinkedActions( nIdAction ) );
            }
        }
        // Add CSRF token
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_MODIFY_ACTION ) );
        model.put( MARK_TOKEN_CHANGE_ORDER_TASK, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_CHANGE_ORDER_TASK ) );
        model.put( MARK_TOKEN_UPDATE_TASK_ORDER, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_UPDATE_TASK_ORDER ) );
        model.put( MARK_TOKEN_CREATE_PREREQUISITE, SecurityTokenService.getInstance( ).getToken( request, JSP_GET_CREATE_PREREQUISITE ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_ACTION, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Get the list of prerequisites services
     * 
     * @param locale
     *            The locale
     * @return The list of prerequisite services
     */
    private ReferenceList getPrerequisiteServiceRefList( Locale locale )
    {
        ReferenceList refList = new ReferenceList( );

        for ( IAutomaticActionPrerequisiteService service : _prerequisiteManagementService.getPrerequisiteServiceList( ) )
        {
            refList.addItem( service.getPrerequisiteType( ), I18nService.getLocalizedString( service.getTitleI18nKey( ), locale ) );
        }

        return refList;
    }

    /**
     * Perform the workflow modification
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doModifyAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );
        Action action = null;

        if ( nIdAction != WorkflowUtils.CONSTANT_ID_NULL )
        {
            action = _actionService.findByPrimaryKey( nIdAction );
        }

        if ( action == null )
        {
            throw new AccessDeniedException( LOG_ACTION_NOT_FOUND + nIdAction );
        }

        if ( request.getParameter( PARAMETER_CANCEL ) == null )
        {
            String strError = getActionData( request, action, getJspModifyAction( request, nIdAction ) );

            if ( strError != null )
            {
                return strError;
            }

            if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_ACTION ) )
            {
                throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
            }

            _actionService.update( action );
        }

        if ( request.getParameter( PARAMETER_APPLY ) != null )
        {
            return getJspModifyAction( request, nIdAction );
        }

        return getJspModifyWorkflow( request, action.getWorkflow( ).getId( ), PANE_ACTIONS );
    }

    /**
     * Replace the linked actions of an action by the ones checked in the linked actions pane
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             if the action does not exist or the security token is invalid
     * @return The URL to go after performing the action
     */
    public String doModifyLinkedActions( HttpServletRequest request ) throws AccessDeniedException
    {
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        int nIdAction = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_ACTION ) );
        Action action = ( nIdAction != WorkflowUtils.CONSTANT_ID_NULL ) ? _actionService.findByPrimaryKey( nIdAction ) : null;

        if ( action == null )
        {
            throw new AccessDeniedException( LOG_ACTION_NOT_FOUND + nIdAction );
        }

        String strReturnUrl = getJspModifyAction( request, nIdAction, PANE_LINKED_ACTIONS );
        String [ ] strIdsLinkedAction = request.getParameterValues( PARAMETER_ID_LINKED_ACTION );

        if ( _workflowService.isDisplayTasksForm( nIdAction, getLocale( ) ) )
        {
            // nothing is saved: an action with a task that requires a form cannot be linked
            return ArrayUtils.isNotEmpty( strIdsLinkedAction )
                    ? AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_ACTION_NOT_LINKABLE, AdminMessage.TYPE_STOP, strReturnUrl )
                    : strReturnUrl;
        }

        Set<String> setAllowedIds = new HashSet<>( );
        getAvailableActionsToLink( nIdAction, action.getWorkflow( ).getId( ) ).forEach( item -> setAllowedIds.add( item.getCode( ) ) );
        getLinkedActions( nIdAction ).forEach( item -> setAllowedIds.add( item.getCode( ) ) );

        Collection<Integer> listIdsLinkedAction = new LinkedHashSet<>( );
        boolean bRefused = false;

        if ( ArrayUtils.isNotEmpty( strIdsLinkedAction ) )
        {
            for ( String strIdLinkedAction : strIdsLinkedAction )
            {
                if ( setAllowedIds.contains( strIdLinkedAction ) )
                {
                    listIdsLinkedAction.add( WorkflowUtils.convertStringToInt( strIdLinkedAction ) );
                }
                else
                {
                    bRefused = true;
                }
            }
        }

        action.setListIdsLinkedAction( listIdsLinkedAction );
        _actionService.removeLinkedActions( nIdAction );
        _actionService.createLinkedActions( action );

        // the links that can be made are saved; the others (action with a task that requires a form, action of another workflow...) are told
        return bRefused ? AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_LINKED_ACTIONS_REFUSED, AdminMessage.TYPE_WARNING, strReturnUrl )
                : strReturnUrl;
    }

    /**
     * Gets the confirmation page of remove all Directory Record
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of delete all Directory Record
     */
    public String getConfirmRemoveAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );

        UrlItem url = new UrlItem( JSP_DO_REMOVE_ACTION );
        url.addParameter( PARAMETER_ID_ACTION, strIdAction );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_REMOVE_ACTION ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_ACTION, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doRemoveAction( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_REMOVE_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );
        Action action = _actionService.findByPrimaryKey( nIdAction );

        if ( action != null )
        {
            _prerequisiteManagementService.deletePrerequisiteByAction( nIdAction );
            _actionService.remove( nIdAction );
            _actionService.decrementOrderByOne( action.getOrder( ), action.getWorkflow( ).getId( ) );

            return getJspModifyWorkflow( request, action.getWorkflow( ).getId( ), PANE_ACTIONS );
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Insert a new task in an Action
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doInsertTask( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );
        String strTaskTypeKey = request.getParameter( PARAMETER_TASK_TYPE_KEY );
        String strUid = UUID.randomUUID().toString();
        Action action = _actionService.findByPrimaryKey( nIdAction );
        ITask task = _taskFactory.newTask( strTaskTypeKey, getLocale( ) );

        if ( ( action != null ) && ( task != null ) )
        {
            task.setAction( action );
            task.setUid(strUid);

            // get the maximum order number in this workflow and set max+1
            int nMaximumOrder = _taskService.findMaximumOrderByActionId( action.getId( ) );
            task.setOrder( nMaximumOrder + 1 );

            _taskService.create( task );
            _taskComponentManager.doCreateDefaultConfig(task);

            // If the task requires a form, then remove any links to the action
            if ( task.getTaskType( ).isFormTaskRequired( ) )
            {
                _actionService.removeLinkedActions( nIdAction );
            }
        }

        return getJspModifyAction( request, nIdAction, PANE_TASKS );
    }

    /**
     * Gets the workflow creation page
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String getModifyTask( HttpServletRequest request ) throws AccessDeniedException
    {
        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        int nIdTask = WorkflowUtils.convertStringToInt( strIdTask );
        ITask task = _taskService.findByPrimaryKey( nIdTask, getLocale( ) );

        if ( task == null )
        {
            throw new AccessDeniedException( "Task not found for ID " + nIdTask );
        }

        Map<String, Object> model = new HashMap<>( );

        Action action = _actionService.findByPrimaryKey( task.getAction( ).getId( ) );

        if ( action == null )
        {
            throw new AccessDeniedException( LOG_ACTION_NOT_FOUND + task.getAction( ).getId( ) );
        }

        model.put( MARK_TASK, task );
        model.put( MARK_TASK_CONFIG, HtmlMarkup.of( _taskComponentManager.getDisplayConfigForm( request, getLocale( ), task ) ) );
        model.put( MARK_LOCALE, getLocale( ) );
        model.put( MARK_ACTION, action );
        model.put( MARK_WORKFLOW, _workflowService.findByPrimaryKey( action.getWorkflow( ).getId( ) ) );

        if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
        {
            model.put( MARK_STATE, _stateService.findByPrimaryKey( action.getListIdStateBefore( ).get( 0 ) ) );
        }
        // Add CSRF Token
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_MODIFY_TASK ) );

        setPageTitleProperty( PROPERTY_MODIFY_TASK_PAGE_TITLE );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_TASK, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Modify task
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doModifyTask( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_TASK ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        int nIdTask = WorkflowUtils.convertStringToInt( strIdTask );
        ITask task = _taskService.findByPrimaryKey( nIdTask, getLocale( ) );

        if ( task != null )
        {
            Action action = _actionService.findByPrimaryKey( task.getAction( ).getId( ) );

            if ( request.getParameter( PARAMETER_CANCEL ) == null )
            {
                String strError;
                try
                {
                    strError = _taskComponentManager.doSaveConfig( request, getLocale( ), task );
                }
                catch( TaskConfigNotSavedException e )
                {
                    // the cause is already in the log
                    strError = AdminMessageService.getMessageUrl( request, MESSAGE_ERROR_CONFIG_NOT_SAVED, AdminMessage.TYPE_STOP );
                }

                if ( strError != null )
                {
                    return strError;
                }

                if ( request.getParameter( PARAMETER_APPLY ) != null )
                {
                    return getJspModifyTask( request, nIdTask );
                }
            }

            if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
            {
                return getJspModifyReflexiveAction( request, action.getListIdStateBefore( ).get( 0 ) );
            }

            return getJspModifyAction( request, task.getAction( ).getId( ), PANE_TASKS );
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Gets the confirmation page of remove task
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of delete Task
     */
    public String getConfirmRemoveTask( HttpServletRequest request ) throws AccessDeniedException
    {
        String strId = request.getParameter( PARAMETER_ID_TASK );

        if ( StringUtils.isEmpty( strId ) || !StringUtils.isNumeric( strId ) )
        {
            return getJspManageWorkflow( request );
        }

        int nIdTask = Integer.parseInt( strId );
        ITask task = _taskService.findByPrimaryKey( nIdTask, getLocale( ) );

        if ( ( task == null ) || ( task.getAction( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        Action action = _actionService.findByPrimaryKey( task.getAction( ).getId( ) );
        UrlItem url;

        if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
        {
            url = new UrlItem( JSP_DO_REMOVE_TASK_FROM_REFLEXIVE_ACTION );
            url.addParameter( PARAMETER_ID_TASK, strId );
            url.addParameter( PARAMETER_ID_STATE, action.getListIdStateBefore( ).get( 0 ) );
            url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_REMOVE_TASK_FROM_REFLEXIVE_ACTION ) );
        }
        else
        {
            url = new UrlItem( JSP_DO_REMOVE_TASK );
            url.addParameter( PARAMETER_ID_TASK, strId );
            url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_REMOVE_TASK ) );
        }

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_TASK, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Remove all workflow record of the workflow
     * 
     * @param request
     *            The HTTP request
     * @param isReflexiveTask
     *            Set to true if a Reflexive Task ( automatic action ) is being removed, set to false otherwise
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     */
    public String doRemoveTask( HttpServletRequest request, boolean isReflexiveTask ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token for both types of Task forms
        if ( !isReflexiveTask && !SecurityTokenService.getInstance( ).validate( request, JSP_DO_REMOVE_TASK ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        int nIdTask = WorkflowUtils.convertStringToInt( strIdTask );
        ITask task = _taskService.findByPrimaryKey( nIdTask, getLocale( ) );

        if ( ( task != null ) && ( task.getTaskType( ) != null ) )
        {
            List<String> listErrors = new ArrayList<>( );

            if ( !TaskRemovalListenerService.getService( ).checkForRemoval( strIdTask, listErrors, getLocale( ) ) )
            {
                MessageHtml cause = AdminMessageService.getFormattedList( listErrors, getLocale( ) );
                Object [ ] arguments = {
                        cause
                };

                return AdminMessageService.getMessageUrlReturningTo( request, MESSAGE_CAN_NOT_REMOVE_TASK, arguments, AdminMessage.TYPE_STOP,
                        getJspModifyAction( request, task.getAction( ).getId( ) ) );
            }

            if ( task.getTaskType( ).isConfigRequired( ) )
            {
                task.doRemoveConfig( );
            }

            _taskService.remove( nIdTask );
            _taskService.decrementOrderByOne( task.getOrder( ), task.getAction( ).getId( ) );

            Action action = _actionService.findByPrimaryKey( task.getAction( ).getId( ) );

            if ( action != null )
            {
                return getJspModifyAction( request, task.getAction( ).getId( ), PANE_TASKS );
            }
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Gets the confirmation page of copy task
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of copy Task
     */
    public String getConfirmCopyTask( HttpServletRequest request ) throws AccessDeniedException
    {
        String strId = request.getParameter( PARAMETER_ID_TASK );

        if ( StringUtils.isEmpty( strId ) || !StringUtils.isNumeric( strId ) )
        {
            return getJspManageWorkflow( request );
        }

        UrlItem url;

        url = new UrlItem( JSP_DO_COPY_TASK );
        url.addParameter( PARAMETER_ID_TASK, strId );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_COPY_TASK ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_COPY_TASK, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * copy the task whose key is specified in the Http request
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The URL to go after performing the action
     * @throws InvocationTargetException
     *             the {@link InvocationTargetException}
     * @throws IllegalAccessException
     *             the {@link IllegalAccessException}
     * @throws NoSuchMethodException
     *             the {@link NoSuchMethodException}
     */
    public String doCopyTask( HttpServletRequest request )
            throws AccessDeniedException, NoSuchMethodException, IllegalAccessException, InvocationTargetException
    {
        // Control the validity of the CSRF Token when duplicating regular tasks or Reflexive tasks
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_COPY_TASK ) )
        {
            throw new AccessDeniedException( MESSAGE_ERROR_INVALID_SECURITY_TOKEN );
        }

        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        ITask taskToCopy;
        int nIdTaskToCopy = WorkflowUtils.convertStringToInt( strIdTask );
        taskToCopy = _taskService.findByPrimaryKey( nIdTaskToCopy, request.getLocale( ) );

        if ( ( taskToCopy == null ) || ( taskToCopy.getAction( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        doCopyTaskWithModifiedParam( taskToCopy, null );

        Action action = _actionService.findByPrimaryKey( taskToCopy.getAction( ).getId( ) );

        if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
        {
            return getJspModifyReflexiveAction( request, action.getListIdStateBefore( ).get( 0 ) );
        }

        return getJspModifyAction( request, taskToCopy.getAction( ).getId( ), PANE_TASKS );
    }

    /**
     * Copy the task whose key is specified in the Http request and update param if exists
     * 
     * @param taskToCopy
     *            the task to copy
     * @param mapParamToChange
     *            the map of (Param, Value) to change
     * @throws NoSuchMethodException
     *             NoSuchMethodException the {@link NoSuchMethodException}
     * @throws IllegalAccessException
     *             IllegalAccessException the {@link IllegalAccessException}
     * @throws InvocationTargetException
     *             InvocationTargetException the {@link InvocationTargetException}
     */
    public void doCopyTaskWithModifiedParam( ITask taskToCopy, Map<String, String> mapParamToChange )
            throws NoSuchMethodException, IllegalAccessException, InvocationTargetException
    {
        // Save nIdTaskToCopy
        Integer nIdTaskToCopy = taskToCopy.getId( );

        // get the maximum order number in this workflow and set max+1
        int nMaximumOrder = _taskService.findMaximumOrderByActionId( taskToCopy.getAction( ).getId( ) );
        taskToCopy.setOrder( nMaximumOrder + 1 );
        // the copy is a new task: it must not share the uid of the original
        taskToCopy.setUid( UUID.randomUUID( ).toString( ) );

        // Create the new task (taskToCopy id will be update with the new
        // idTask)
        _taskService.create( taskToCopy );

        // get all taskConfigService
        List<ITaskConfigService> listTaskConfigService = CDI.current( ).select( ITaskConfigService.class ).stream( ).toList( );

        // For each taskConfigService, update parameter if exists
        for ( ITaskConfigService taskConfigService : listTaskConfigService )
        {
            ITaskConfig taskConfig = taskConfigService.findByPrimaryKey( nIdTaskToCopy );

            if ( taskConfig != null )
            {
                taskConfig.setIdTask( taskToCopy.getId( ) );

                if ( mapParamToChange != null )
                {
                    EntrySetMapIterator it = new EntrySetMapIterator( mapParamToChange );

                    while ( it.hasNext( ) )
                    {
                        String key = (String) it.next( );
                        String value = (String) it.getValue( );
                        MethodUtil.set( taskConfig, key, value );
                    }
                }

                taskConfigService.create( taskConfig );
            }
        }
    }

    /**
     * Returns advanced parameters form
     * 
     * @param request
     *            The Http request
     * @return Html form
     */
    public String getManageAdvancedParameters( HttpServletRequest request )
    {
        if ( !RBACService.isAuthorized( Action.RESOURCE_TYPE, RBAC.WILDCARD_RESOURCES_ID, ActionResourceIdService.PERMISSION_MANAGE_ADVANCED_PARAMETERS,
                (User) getUser( ) ) )
        {
            return getManageWorkflow( request );
        }

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MANAGE_ADVANCED_PARAMETERS, getLocale( ) );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * return a reference list wich contains the different state of a workflow
     * 
     * @param locale
     *            the locale
     * @return reference list of workflow state
     */
    private ReferenceList getRefListActive( Locale locale )
    {
        ReferenceList refListState = new ReferenceList( );
        String strAll = I18nService.getLocalizedString( PROPERTY_ALL, locale );
        String strYes = I18nService.getLocalizedString( PROPERTY_YES, locale );
        String strNo = I18nService.getLocalizedString( PROPERTY_NO, locale );

        refListState.addItem( -1, strAll );
        refListState.addItem( 1, strYes );
        refListState.addItem( 0, strNo );

        return refListState;
    }

    /**
     * return url of the jsp modify workflow
     * 
     * @param request
     *            The HTTP request
     * @param nIdWorkflow
     *            the key of workflow to modify
     * @return return url of the jsp modify workflows
     */
    private String getJspModifyWorkflow( HttpServletRequest request, int nIdWorkflow )
    {
        return getJspModifyWorkflow( request, nIdWorkflow, null );
    }

    /**
     * return url of the jsp modify workflow
     * 
     * @param request
     *            The HTTP request
     * @param nIdWorkflow
     *            the key of workflow to modify
     * @param strPane
     *            The pane to display
     * @return return url of the jsp modify workflows
     */
    private String getJspModifyWorkflow( HttpServletRequest request, int nIdWorkflow, String strPane )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_MODIFY_WORKFLOW );
        url.addParameter( PARAMETER_ID_WORKFLOW, nIdWorkflow );

        if ( strPane != null )
        {
            url.addParameter( PARAMETER_PANE, strPane );
        }

        return url.getUrl( );
    }

    /**
     * Return url of the jsp modify action
     * 
     * @param request
     *            The HTTP request
     * @param nIdTask
     *            the id task
     * @return return url of the jsp modify action
     */
    private String getJspModifyTask( HttpServletRequest request, int nIdTask )
    {
        return AppPathService.getBaseUrl( request ) + JSP_MODIFY_TASK + "?" + PARAMETER_ID_TASK + "=" + nIdTask;
    }

    /**
     * Return url of the jsp modify action
     * 
     * @param request
     *            The HTTP request
     * @param nIdAction
     *            The key of action to modify
     * @return return url of the jsp modify action
     */
    private String getJspModifyAction( HttpServletRequest request, int nIdAction )
    {
        return getJspModifyAction( request, nIdAction, null );
    }

    /**
     * Return url of the jsp modify action, opened on a given pane
     *
     * @param request
     *            The HTTP request
     * @param nIdAction
     *            The key of action to modify
     * @param strPane
     *            The pane to display, or null for the default one
     * @return return url of the jsp modify action
     */
    private String getJspModifyAction( HttpServletRequest request, int nIdAction, String strPane )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_MODIFY_ACTION );
        url.addParameter( PARAMETER_ID_ACTION, nIdAction );

        if ( strPane != null )
        {
            url.addParameter( PARAMETER_PANE, strPane );
        }

        return url.getUrl( );
    }

    /**
     * Get the absolute URL of the JSP to modify the automatic reflexive action of a state
     * 
     * @param request
     *            The request
     * @param nIdState
     *            The id of the state
     * @return The absolute URL to the JSP
     */
    private String getJspModifyReflexiveAction( HttpServletRequest request, int nIdState )
    {
        UrlItem urlItem = new UrlItem( JSP_MODIFY_REFLEXIVE_ACTION );
        urlItem.addParameter( PARAMETER_ID_STATE, nIdState );

        return AppPathService.getBaseUrl( request ) + urlItem.getUrl( );
    }

    /**
     * Changes the order of a given state (the way it will be displayed in the list)
     * 
     * @param request
     *            The HTTP request
     * @return return url of the jsp change order state
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doChangeOrderState( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_CHANGE_ORDER_STATE );

        // gets the state which needs to be changed (order)
        String strStateId = request.getParameter( PARAMETER_ID_STATE );
        String strOrderToSet = request.getParameter( PARAMETER_ORDER_ID );
        int nStateId = 0;
        int nOrderToSet = 0;

        if ( StringUtils.isNotBlank( strStateId ) )
        {
            nStateId = WorkflowUtils.convertStringToInt( strStateId );
        }

        if ( StringUtils.isNotBlank( strOrderToSet ) )
        {
            nOrderToSet = WorkflowUtils.convertStringToInt( strOrderToSet );
        }

        State stateToChangeOrder = _stateService.findByPrimaryKey( nStateId );

        if ( ( stateToChangeOrder == null ) || ( stateToChangeOrder.getWorkflow( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        // The states reordered are the ones of the workflow of the state, not of a workflow given in the request
        int nWorkflowId = stateToChangeOrder.getWorkflow( ).getId( );

        // order goes up
        if ( nOrderToSet < stateToChangeOrder.getOrder( ) )
        {
            List<State> listWithOrderAfterChosen = _stateService.findStatesAfterOrder( nOrderToSet, nWorkflowId );

            for ( State state : listWithOrderAfterChosen )
            {
                if ( state.getOrder( ) != stateToChangeOrder.getOrder( ) )
                {
                    if ( state.getOrder( ) < stateToChangeOrder.getOrder( ) )
                    {
                        state.setOrder( state.getOrder( ) + 1 );
                    }

                    _stateService.update( state );
                }
            }
        }

        // order goes down
        else
        {
            // get all the states with the order lower that the chosen state
            List<State> listWithOrderBetweenChosen = _stateService.findStatesBetweenOrders( stateToChangeOrder.getOrder( ), nOrderToSet, nWorkflowId );

            // for all those states, we decrement the order
            for ( State state : listWithOrderBetweenChosen )
            {
                if ( state.getOrder( ) != stateToChangeOrder.getOrder( ) )
                {
                    state.setOrder( state.getOrder( ) - 1 );
                    _stateService.update( state );
                }
            }
        }

        // for the chosen one, we change its order too
        stateToChangeOrder.setOrder( nOrderToSet );
        _stateService.update( stateToChangeOrder );

        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_MODIFY_WORKFLOW );
        url.addParameter( PARAMETER_ID_WORKFLOW, nWorkflowId );

        return url.getUrl( );
    }

    /**
     * Changes the order of a given action (the way it will be displayed in the list)
     * 
     * @param request
     *            The HTTP request
     * @return return url of the jsp change order action
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doChangeOrderAction( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_CHANGE_ORDER_ACTION );

        // gets the action which needs to be changed (order)
        String strActionId = request.getParameter( PARAMETER_ID_ACTION );
        String strOrderToSet = request.getParameter( PARAMETER_ORDER_ACTION_ID );
        int nActionId = 0;
        int nOrderToSet = 0;

        if ( StringUtils.isNotBlank( strActionId ) )
        {
            nActionId = WorkflowUtils.convertStringToInt( strActionId );
        }

        if ( StringUtils.isNotBlank( strOrderToSet ) )
        {
            nOrderToSet = WorkflowUtils.convertStringToInt( strOrderToSet );
        }

        Action actionToChangeOrder = _actionService.findByPrimaryKey( nActionId );

        if ( ( actionToChangeOrder == null ) || ( actionToChangeOrder.getWorkflow( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        // The actions reordered are the ones of the workflow of the action, not of a workflow given in the request
        int nWorkflowId = actionToChangeOrder.getWorkflow( ).getId( );

        // order goes up
        if ( nOrderToSet < actionToChangeOrder.getOrder( ) )
        {
            List<Action> listWithOrderAfterChosen = _actionService.findStatesAfterOrder( nOrderToSet, nWorkflowId );

            for ( Action action : listWithOrderAfterChosen )
            {
                if ( action.getOrder( ) != actionToChangeOrder.getOrder( ) )
                {
                    if ( action.getOrder( ) < actionToChangeOrder.getOrder( ) )
                    {
                        action.setOrder( action.getOrder( ) + 1 );
                    }

                    _actionService.updateActionWithoutStates( action );
                }
            }
        }

        // order goes down
        else
        {
            // get all the actions with the order lower that the chosen action
            List<Action> listWithOrderBetweenChosen = _actionService.findStatesBetweenOrders( actionToChangeOrder.getOrder( ), nOrderToSet, nWorkflowId );

            // for all those action, we decrement the order
            for ( Action action : listWithOrderBetweenChosen )
            {
                if ( action.getOrder( ) != actionToChangeOrder.getOrder( ) )
                {
                    action.setOrder( action.getOrder( ) - 1 );
                    _actionService.updateActionWithoutStates( action );
                }
            }
        }

        // for the chosen one, we change its order too
        actionToChangeOrder.setOrder( nOrderToSet );
        _actionService.update( actionToChangeOrder );

        return getJspModifyWorkflow( request, nWorkflowId, PANE_ACTIONS );
    }

    /**
     * Changes the order of a given task (the way it will be displayed in the list)
     * 
     * @param request
     *            The HTTP request
     * @return return url of the jsp change order task
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    public String doChangeOrderTask( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_CHANGE_ORDER_TASK );

        // gets the task which needs to be changed (order)
        String strTaskId = request.getParameter( PARAMETER_ID_TASK );
        String strOrderToSet = request.getParameter( PARAMETER_ORDER_TASK_ID );
        int nTaskId = 0;
        int nOrderToSet = 0;

        if ( StringUtils.isNotBlank( strTaskId ) )
        {
            nTaskId = WorkflowUtils.convertStringToInt( strTaskId );
        }

        if ( StringUtils.isNotBlank( strOrderToSet ) )
        {
            nOrderToSet = WorkflowUtils.convertStringToInt( strOrderToSet );
        }

        ITask taskToChangeOrder = _taskService.findByPrimaryKey( nTaskId, this.getLocale( ) );

        if ( ( taskToChangeOrder == null ) || ( taskToChangeOrder.getAction( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        // order goes up
        if ( nOrderToSet < taskToChangeOrder.getOrder( ) )
        {
            List<ITask> listWithOrderAfterChosen = _taskService.findTasksAfterOrder( nOrderToSet, taskToChangeOrder.getAction( ).getId( ), this.getLocale( ) );

            for ( ITask task : listWithOrderAfterChosen )
            {
                if ( task.getOrder( ) != taskToChangeOrder.getOrder( ) )
                {
                    if ( task.getOrder( ) < taskToChangeOrder.getOrder( ) )
                    {
                        task.setOrder( task.getOrder( ) + 1 );
                    }

                    _taskService.update( task );
                }
            }
        }

        // order goes down
        else
        {
            // get all the actions with the order lower that the chosen action
            List<ITask> listWithOrderBetweenChosen = _taskService.findTasksBetweenOrders( taskToChangeOrder.getOrder( ), nOrderToSet,
                    taskToChangeOrder.getAction( ).getId( ), this.getLocale( ) );

            // for all those action, we decrement the order
            for ( ITask task : listWithOrderBetweenChosen )
            {
                if ( task.getOrder( ) != taskToChangeOrder.getOrder( ) )
                {
                    task.setOrder( task.getOrder( ) - 1 );
                    _taskService.update( task );
                }
            }
        }

        // for the chosen one, we change its order too
        taskToChangeOrder.setOrder( nOrderToSet );
        _taskService.update( taskToChangeOrder );

        Action action = _actionService.findByPrimaryKey( taskToChangeOrder.getAction( ).getId( ) );

        if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
        {
            return getJspModifyReflexiveAction( request, action.getListIdStateBefore( ).get( 0 ) );
        }

        return getJspModifyAction( request, action.getId( ), PANE_TASKS );
    }

    /**
     * Return the URL to go after enabling or disabling a workflow: the workflow screen when the change was made from it (pane parameter), the workflow list
     * otherwise
     * 
     * @param request
     *            The HTTP request
     * @param nIdWorkflow
     *            The id of the workflow
     * @return the URL to redirect to
     */
    private String getJspAfterStatusChange( HttpServletRequest request, int nIdWorkflow )
    {
        String strPane = request.getParameter( PARAMETER_PANE );

        if ( StringUtils.isNotBlank( strPane ) )
        {
            return getJspModifyWorkflow( request, nIdWorkflow, strPane );
        }

        return getJspManageWorkflow( request );
    }

    /**
     * Checks the security token of an action
     * 
     * @param request
     *            The HTTP request
     * @param strAction
     *            The action (key of the token)
     * @throws AccessDeniedException
     *             if the security token is invalid
     */
    private void checkSecurityToken( HttpServletRequest request, String strAction ) throws AccessDeniedException
    {
        if ( !SecurityTokenService.getInstance( ).validate( request, strAction ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }
    }

    /**
     * return url of the jsp manage workflow
     * 
     * @param request
     *            The HTTP request
     * @return url of the jsp manage workflow
     */
    private String getJspManageWorkflow( HttpServletRequest request )
    {
        return AppPathService.getBaseUrl( request ) + JSP_MANAGE_WORKFLOW;
    }

    /**
     * Return url of the jsp create state
     * 
     * @param request
     *            The HTTP request
     * @param nIdWorkflow
     *            the id of the workflow
     * @return url of the jsp create state
     */
    private String getJspCreateState( HttpServletRequest request, int nIdWorkflow )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_CREATE_STATE );
        url.addParameter( PARAMETER_ID_WORKFLOW, nIdWorkflow );

        return url.getUrl( );
    }

    /**
     * Return url of the jsp modify state
     * 
     * @param request
     *            The HTTP request
     * @param nIdState
     *            the id of the state
     * @return url of the jsp modify state
     */
    private String getJspModifyState( HttpServletRequest request, int nIdState )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_MODIFY_STATE );
        url.addParameter( PARAMETER_ID_STATE, nIdState );

        return url.getUrl( );
    }

    /**
     * Return url of the jsp create action
     * 
     * @param request
     *            The HTTP request
     * @param nIdWorkflow
     *            the id of the workflow
     * @return url of the jsp create action
     */
    private String getJspCreateAction( HttpServletRequest request, int nIdWorkflow )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_CREATE_ACTION );
        url.addParameter( PARAMETER_ID_WORKFLOW, nIdWorkflow );

        return url.getUrl( );
    }

    /**
     * Return url of the states of the workflow of a state, or of the workflow list when the state is unknown
     * 
     * @param request
     *            The HTTP request
     * @param nIdState
     *            the id of the state
     * @return url of the jsp modify workflow on its states, or of the jsp manage workflow
     */
    private String getJspStatesOfWorkflow( HttpServletRequest request, int nIdState )
    {
        State state = _stateService.findByPrimaryKey( nIdState );

        if ( ( state == null ) || ( state.getWorkflow( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        return getJspModifyWorkflow( request, state.getWorkflow( ).getId( ), PANE_STATES );
    }

    /**
     * Get the available linked actions for a given action
     * 
     * @param nIdAction
     *            the ID action
     * @param nIdWorkflow
     *            the id workflow
     * @return a {@link ReferenceList}
     */
    private ReferenceList getAvailableActionsToLink( int nIdAction, int nIdWorkflow )
    {
        ReferenceList listLinkedActions = new ReferenceList( );
        Collection<Integer> listIdsLinkedAction = _actionService.getListIdsLinkedAction( nIdAction );
        ActionFilter filter = new ActionFilter( );
        filter.setAutomaticReflexiveAction( false );
        filter.setIdWorkflow( nIdWorkflow );

        for ( Action actionToLink : _actionService.getListActionByFilter( filter ) )
        {
            /**
             * The action can be linked only if the following conditions are met : - it should not already be in the list of linked action - it should not be
             * the action to link itself - it should not have any task that requires a form
             */
            if ( !listIdsLinkedAction.contains( actionToLink.getId( ) ) && ( actionToLink.getId( ) != nIdAction )
                    && !_workflowService.isDisplayTasksForm( actionToLink.getId( ), null ) )
            {
                listLinkedActions.addItem( actionToLink.getId( ), actionToLink.getName( ) );
            }
        }

        return listLinkedActions;
    }

    /**
     * Get the linked actions of a given id action
     * 
     * @param nIdAction
     *            the id action
     * @return a {@link ReferenceList}
     */
    private ReferenceList getLinkedActions( int nIdAction )
    {
        ReferenceList listLinkedActions = new ReferenceList( );

        for ( int nIdLinkedAction : _actionService.getListIdsLinkedAction( nIdAction ) )
        {
            Action linkedAction = _actionService.findByPrimaryKey( nIdLinkedAction );

            if ( ( linkedAction != null ) && ( linkedAction.getId( ) != nIdAction ) )
            {
                listLinkedActions.addItem( linkedAction.getId( ), linkedAction.getName( ) );
            }
        }

        return listLinkedActions;
    }

    /**
     * Get the selected linked actions
     * 
     * @param action
     *            the action
     * @param request
     *            the HTTP request
     * @return a collection of IDs action
     */
    private Collection<Integer> getSelectedLinkedActions( Action action, HttpServletRequest request )
    {
        Collection<Integer> listIdsLinkedAction = action.getListIdsLinkedAction( );

        if ( listIdsLinkedAction == null )
        {
            listIdsLinkedAction = new LinkedHashSet<>( );
        }

        // Remove unselected id linked action from the list
        String [ ] strUnselectedLinkedActions = request.getParameterValues( PARAMETER_UNSELECT_LINKED_ACTIONS );

        if ( ArrayUtils.isNotEmpty( strUnselectedLinkedActions ) && CollectionUtils.isNotEmpty( listIdsLinkedAction ) )
        {
            Integer [ ] listUnselectedLinkedActions = WorkflowUtils.convertStringToInt( strUnselectedLinkedActions );
            listIdsLinkedAction.removeAll( Arrays.asList( listUnselectedLinkedActions ) );
        }

        // Add selected linked actions
        String [ ] strSelectedLinkedActions = request.getParameterValues( PARAMETER_SELECT_LINKED_ACTIONS );

        if ( ( strSelectedLinkedActions != null ) && ( strSelectedLinkedActions.length > 0 ) )
        {
            Integer [ ] listSelectedLinkedActions = WorkflowUtils.convertStringToInt( strSelectedLinkedActions );
            listIdsLinkedAction.addAll( Arrays.asList( listSelectedLinkedActions ) );
        }

        return listIdsLinkedAction;
    }

    /**
     * Gets the confirmation page of copy state
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of copy State
     */
    public String getConfirmCopyState( HttpServletRequest request ) throws AccessDeniedException
    {
        String strId = request.getParameter( PARAMETER_ID_STATE );

        if ( StringUtils.isEmpty( strId ) || !StringUtils.isNumeric( strId ) )
        {
            return getJspManageWorkflow( request );
        }

        UrlItem url;

        url = new UrlItem( JSP_DO_COPY_STATE );
        url.addParameter( PARAMETER_ID_STATE, strId );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_COPY_STATE ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_COPY_STATE, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * duplicate a state
     * 
     * @param request
     *            The HTTP request
     * @return The URL to go after performing the action
     * @throws InvocationTargetException
     * @throws IllegalAccessException
     * @throws NoSuchMethodException
     * @throws AccessDeniedException 
     */
    public String doCopyState( HttpServletRequest request ) throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_COPY_STATE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        int nIdState = WorkflowUtils.convertStringToInt( strIdState );
        State stateInit = _stateService.findByPrimaryKey( nIdState );

        if ( ( stateInit == null ) || ( stateInit.getWorkflow( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        State stateToCopy = copyStateMethod( request, stateInit );

        // get all the actions of the workflow to copy
        ActionFilter automaticReflexiveActionFilter = new ActionFilter( );
        automaticReflexiveActionFilter.setIdWorkflow( stateToCopy.getWorkflow( ).getId( ) );
        automaticReflexiveActionFilter.setAutomaticReflexiveAction( true );
        automaticReflexiveActionFilter.setIdStateAfter( nIdState );
        automaticReflexiveActionFilter.setIdStateBefore( nIdState );

        List<Action> listAutomaticReflexiveActionsOfWorkflow = _actionService.getListActionByFilter( automaticReflexiveActionFilter );

        for ( Action action : listAutomaticReflexiveActionsOfWorkflow )
        {
            // get the maximum order number in this workflow and set max+1
            int nMaximumOrder = _actionService.findMaximumOrderByWorkflowId( action.getWorkflow( ).getId( ) );
            action.setOrder( nMaximumOrder + 1 );

            // get the linked tasks and duplicate them
            List<ITask> listLinkedTasks = _taskService.getListTaskByIdAction( action.getId( ), this.getLocale( ) );

            action.setStateAfter( stateToCopy );
            action.setUid( UUID.randomUUID( ).toString( ) );
            if ( !action.getListIdStateBefore( ).isEmpty( ) )
            {
            	action.getListIdStateBefore( ).set( 0, stateToCopy.getId( ) );
            }
            _actionService.create( action );

            for ( ITask task : listLinkedTasks )
            {
                // for each we change the linked action
                task.setAction( action );

                // and then we create the new task duplicated
                this.doCopyTaskWithModifiedParam( task, null );
            }
        }

        return getJspModifyWorkflow( request, stateToCopy.getWorkflow( ).getId( ) );
    }


    /**
     * Gets the confirmation page of copy action
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page of copy action
     */
    public String getConfirmCopyAction( HttpServletRequest request ) throws AccessDeniedException
    {
        String strId = request.getParameter( PARAMETER_ID_ACTION );

        if ( StringUtils.isEmpty( strId ) || !StringUtils.isNumeric( strId ) )
        {
            return getJspManageWorkflow( request );
        }

        UrlItem url;

        url = new UrlItem( JSP_DO_COPY_ACTION );
        url.addParameter( PARAMETER_ID_ACTION, strId );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_COPY_ACTION ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_COPY_ACTION, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Duplicate an action
     * 
     * @param request
     *            the request
     * @return the URL of the "modify workflow" page
     * @throws NoSuchMethodException
     *             If a method was not found
     * @throws IllegalAccessException
     *             If an illegal access is performed
     * @throws InvocationTargetException
     *             If an error occurs
     * @throws AccessDeniedException 
     */
    public String doCopyAction( HttpServletRequest request ) throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_COPY_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );

        Action actionInit = _actionService.findByPrimaryKey( nIdAction );

        Action actionToCopy = copyActionMethod( request, actionInit );

        return getJspModifyWorkflow( request, actionToCopy.getWorkflow( ).getId( ), PANE_ACTIONS );
    }

    /**
     * Duplicate a workflow
     * 
     * @param request
     *            the request
     * @return the URL of the workflow management page
     * @throws InvocationTargetException
     *             If a method was not found
     * @throws IllegalAccessException
     *             If an illegal access is performed
     * @throws NoSuchMethodException
     *             If an error occurs
     * @throws AccessDeniedException 
     */
    public String doCopyWorkflow( HttpServletRequest request ) throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        int nId = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_WORKFLOW ) );

        if ( nId == -1 )
        {
            return getJspManageWorkflow( request );
        }

        try
        {
            String json = _workflowJsonService.jsonExportWorkflow( nId );
            int nIdCopy = _workflowJsonService.importWorkflowJson( json, getLocale( ) );
            logAdminAction( AccessLoggerConstants.EVENT_TYPE_CREATE, "workflow.copyWorkflow", Map.of( "id_workflow", nIdCopy, "id_workflow_source", nId ) );
        }
        catch( JsonProcessingException e )
        {
            // the text of the error can quote the configuration of the workflow, it is not written
            LOGGER.error( "The workflow {} could not be copied: {}", nId, e.getClass( ).getSimpleName( ) );
            return AdminMessageService.getMessageUrl( request, ERROR_COPY_WORKFLOW, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_ERROR );
        }

        return getJspManageWorkflow( request );
    }

    public String getConfirmCopyWorkflow( HttpServletRequest request )
    {
        UrlItem url = new UrlItem( JSP_DO_COPY_WORKFLOW );
        url.addParameter( PARAMETER_ID_WORKFLOW, request.getParameter( PARAMETER_ID_WORKFLOW ) );
        url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, WorkflowUtils.CONSTANT_ACTION_MODIFY_WORKFLOW ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_COPY_WORKFLOW, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Copy an action
     * 
     * @param request
     *            the request
     * @param actionToCopy
     *            the action to copy
     * @return action the action
     * @throws NoSuchMethodException
     *             If the method was not found
     * @throws IllegalAccessException
     *             The an illegal access occurs
     * @throws InvocationTargetException
     *             The an error occurs
     */
    private Action copyActionMethod( HttpServletRequest request, Action actionToCopy )
            throws NoSuchMethodException, IllegalAccessException, InvocationTargetException
    {
        // get the action
        String newNameForCopy = I18nService.getLocalizedString( PROPERTY_COPY_OF_ACTION, request.getLocale( ) ) + actionToCopy.getName( );
        actionToCopy.setName( newNameForCopy );

        // get the maximum order number in this workflow and set max+1
        int nMaximumOrder = _actionService.findMaximumOrderByWorkflowId( actionToCopy.getWorkflow( ).getId( ) );
        actionToCopy.setOrder( nMaximumOrder + 1 );
        // the copy is a new action: it must not share the uid of the original
        actionToCopy.setUid( UUID.randomUUID( ).toString( ) );

        // get the linked tasks and duplicate them
        List<ITask> listLinkedTasks = _taskService.getListTaskByIdAction( actionToCopy.getId( ), this.getLocale( ) );
        int idActionOld = actionToCopy.getId( );

        _actionService.create( actionToCopy );
        int idActionNew = actionToCopy.getId( );

        for ( ITask task : listLinkedTasks )
        {
            // for each we change the linked action
            task.setAction( actionToCopy );

            // and then we create the new task duplicated
            this.doCopyTaskWithModifiedParam( task, null );
        }

        _prerequisiteManagementService.copyPrerequisite( idActionOld, idActionNew );
        return actionToCopy;
    }

    /**
     * Method for copying a state
     * 
     * @param request
     *            the request
     * @param stateToCopy
     *            the state to copy
     * @return state the copy of stateToCopy
     */
    private State copyStateMethod( HttpServletRequest request, State stateToCopy )
    {
        String newNameForCopy = I18nService.getLocalizedString( PROPERTY_COPY_OF_STATE, request.getLocale( ) ) + stateToCopy.getName( );
        stateToCopy.setName( newNameForCopy );
        // get the maximum order number in this workflow and set max+1
        int nMaximumOrder = _stateService.findMaximumOrderByWorkflowId( stateToCopy.getWorkflow( ).getId( ) );
        stateToCopy.setOrder( nMaximumOrder + 1 );
        // the copy is a new state: it must not share the uid of the original
        stateToCopy.setUid( UUID.randomUUID( ).toString( ) );
        // a workflow has only one initial state: the copy of the initial state is a regular state
        stateToCopy.setInitialState( false );
        _stateService.create( stateToCopy );
        return stateToCopy;
    }

    /**
     * Updates the order of states
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String doUpdateStateOrder( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_UPDATE_STATE_ORDER );

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = null;

        if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
        {
            workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        }

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        _stateService.initializeStateOrder( nIdWorkflow );

        return getJspModifyWorkflow( request, nIdWorkflow, PANE_STATES );
    }

    /**
     * Updates the order of actions
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String doUpdateActionOrder( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_UPDATE_ACTION_ORDER );

        String strIdWorkflow = request.getParameter( PARAMETER_ID_WORKFLOW );
        int nIdWorkflow = WorkflowUtils.convertStringToInt( strIdWorkflow );
        Workflow workflow = null;

        if ( nIdWorkflow != WorkflowUtils.CONSTANT_ID_NULL )
        {
            workflow = _workflowService.findByPrimaryKey( nIdWorkflow );
        }

        if ( workflow == null )
        {
            throw new AccessDeniedException( LOG_WORKFLOW_NOT_FOUND + nIdWorkflow );
        }

        // only the order of the actions changes: their states before and their linked actions are kept (ActionService.initializeActionOrder
        // saves the actions without them, which removes them)
        ActionFilter filter = new ActionFilter( );
        filter.setIdWorkflow( nIdWorkflow );
        List<Action> listActions = _actionService.getListActionByFilter( filter ).stream( ).filter( action -> !action.isAutomaticReflexiveAction( ) )
                .sorted( Comparator.comparingInt( Action::getId ) ).collect( Collectors.toList( ) );
        int nOrder = 1;

        for ( Action action : listActions )
        {
            Action actionStored = _actionService.findByPrimaryKey( action.getId( ) );

            if ( actionStored != null )
            {
                actionStored.setOrder( nOrder++ );
                _actionService.updateActionWithoutStates( actionStored );
            }
        }

        return getJspModifyWorkflow( request, nIdWorkflow, PANE_ACTIONS );
    }

    /**
     * Updates the order of tasks
     * 
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return The workflow creation page
     */
    public String doUpdateTaskOrder( HttpServletRequest request ) throws AccessDeniedException
    {
        checkSecurityToken( request, JSP_DO_UPDATE_TASK_ORDER );

        String strIdAction = request.getParameter( PARAMETER_ID_ACTION );
        int nIdAction = WorkflowUtils.convertStringToInt( strIdAction );
        Action action = null;

        if ( nIdAction != WorkflowUtils.CONSTANT_ID_NULL )
        {
            action = _actionService.findByPrimaryKey( nIdAction );
        }

        if ( action == null )
        {
            throw new AccessDeniedException( LOG_ACTION_NOT_FOUND + nIdAction );
        }

        _taskService.initializeTaskOrder( nIdAction, this.getLocale( ) );

        if ( action.isAutomaticReflexiveAction( ) && !action.getListIdStateBefore( ).isEmpty( ) )
        {
            return getJspModifyReflexiveAction( request, action.getListIdStateBefore( ).get( 0 ) );
        }

        return getJspModifyAction( request, nIdAction, PANE_TASKS );
    }

    /**
     * Get the modify reflexive action page
     * 
     * @param request
     *            The request
     * @return The modify reflexive action page, or the manage workflow page if no valid state id is specified
     */
    public String getModifyReflexiveAction( HttpServletRequest request )
    {
        String strIdState = request.getParameter( PARAMETER_ID_STATE );

        if ( StringUtils.isEmpty( strIdState ) || !StringUtils.isNumeric( strIdState ) )
        {
            return getManageWorkflow( request );
        }

        Locale locale = AdminUserService.getLocale( request );
        int nIdState = Integer.parseInt( strIdState );
        State state = _stateService.findByPrimaryKey( nIdState );

        if ( ( state == null ) || ( state.getWorkflow( ) == null ) )
        {
            return getManageWorkflow( request );
        }

        Map<String, Object> model = new HashMap<>( );

        List<Action> listActions = getAutomaticReflexiveActionsFromState( nIdState );
        List<ITask> listTasks = new ArrayList<>( );

        if ( CollectionUtils.isNotEmpty( listActions ) )
        {
            for ( Action action : listActions )
            {
                List<ITask> listTasksFound = _taskService.getListTaskByIdAction( action.getId( ), locale );

                if ( CollectionUtils.isNotEmpty( listTasksFound ) )
                {
                    listTasks.addAll( listTasksFound );
                }
            }

            model.put( MARK_ACTION, listActions.get( 0 ) );
        }

        ReferenceList refListTaskType = new ReferenceList( );
        Collection<ITaskType> taskTypeList = _taskFactory.getAllTaskTypes( );

        for ( ITaskType taskType : taskTypeList )
        {
            if ( _taskFactory.newTask( taskType.getKey( ), getLocale( ) ).getTaskType( ).isTaskForAutomaticAction( ) )
            {
                refListTaskType.addItem( taskType.getKey( ), I18nService.getLocalizedString( taskType.getTitleI18nKey( ), getLocale( ) ) );
            }
        }

        model.put( MARK_TASK_LIST, listTasks );
        model.put( MARK_TASK_TYPE_LIST, refListTaskType );
        model.put( MARK_NUMBER_TASK, listTasks.size( ) );
        model.put( MARK_STATE, state );
        model.put( MARK_WORKFLOW, _workflowService.findByPrimaryKey( state.getWorkflow( ).getId( ) ) );
        model.put( MARK_LOCALE, locale );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_MODIFY_REFLEXIVE_ACTION ) );
        model.put( MARK_TOKEN_CHANGE_ORDER_TASK, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_CHANGE_ORDER_TASK ) );
        model.put( MARK_TOKEN_UPDATE_TASK_ORDER, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_UPDATE_TASK_ORDER ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_MODIFY_REFLEXIVE_ACTION, locale, model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Do create a task and add it to the reflexive action of a state
     * 
     * @param request
     *            The request
     * @return The next URL to redirect to
     * @throws AccessDeniedException 
     */
    public String doAddTaskToReflexiveAction( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_MODIFY_REFLEXIVE_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdState = request.getParameter( PARAMETER_ID_STATE );

        if ( StringUtils.isEmpty( strIdState ) || !StringUtils.isNumeric( strIdState ) )
        {
            return getJspManageWorkflow( request );
        }

        int nIdState = Integer.parseInt( strIdState );
        State state = _stateService.findByPrimaryKey( nIdState );

        if ( ( state == null ) || ( state.getWorkflow( ) == null ) )
        {
            return getJspManageWorkflow( request );
        }

        Locale locale = AdminUserService.getLocale( request );
        List<Action> listActions = getAutomaticReflexiveActionsFromState( nIdState );
        Action action;

        if ( CollectionUtils.isNotEmpty( listActions ) )
        {
            action = listActions.get( 0 );
        }
        else
        {
            List<Icon> listIcons = _iconService.getListIcons( );
            action = new Action( );

            //action.setStateBefore( state );
            List<Integer> lstStateBefore = Arrays.asList( state.getId( ) );
            action.setListIdStateBefore( lstStateBefore );
            action.setStateAfter( state );
            action.setAutomaticReflexiveAction( true );
            action.setAutomaticState( false );
            action.setDescription( StringUtils.EMPTY );
            action.setIcon( listIcons.get( 0 ) );
            action.setName( I18nService.getLocalizedString( MESSAGE_REFLEXIVE_ACTION_NAME, locale ) + " " + state.getName( ) );
            action.setMassAction( false );
            action.setOrder( 0 );
            action.setWorkflow( state.getWorkflow( ) );
            action.setUid( UUID.randomUUID( ).toString( ) );
            _actionService.create( action );
        }

        String strTaskTypeKey = request.getParameter( PARAMETER_TASK_TYPE_KEY );
        ITask task = _taskFactory.newTask( strTaskTypeKey, locale );

        if ( ( task != null ) && task.getTaskType( ).isTaskForAutomaticAction( ) )
        {
            task.setAction( action );

            // get the maximum order number in this workflow and set max+1
            int nMaximumOrder = _taskService.findMaximumOrderByActionId( action.getId( ) );
            task.setOrder( nMaximumOrder + 1 );

            _taskService.create( task );
        }

        return getJspModifyReflexiveAction( request, nIdState );
    }

    /**
     * Do delete a task and remove it from the reflexive action of a state. If the action has no more task, then it is removed
     * 
     * @param request
     *            The request
     * @return The next URL to redirect to
     * @throws AccessDeniedException
     *             If the user is not allowed to access this feature
     */
    public String doRemoveTaskFromReflexiveAction( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_REMOVE_TASK_FROM_REFLEXIVE_ACTION ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strIdState = request.getParameter( PARAMETER_ID_STATE );
        String strIdTask = request.getParameter( PARAMETER_ID_TASK );

        if ( StringUtils.isEmpty( strIdState ) || !StringUtils.isNumeric( strIdState ) || StringUtils.isEmpty( strIdTask )
                || !StringUtils.isNumeric( strIdTask ) )
        {
            return getManageWorkflow( request );
        }

        Locale locale = AdminUserService.getLocale( request );
        int nIdState = Integer.parseInt( strIdState );

        doRemoveTask( request, true );

        List<Action> listActions = getAutomaticReflexiveActionsFromState( nIdState );

        if ( CollectionUtils.isNotEmpty( listActions ) )
        {
            for ( Action action : listActions )
            {
                List<ITask> listTasks = _taskService.getListTaskByIdAction( action.getId( ), locale );

                if ( ( listTasks == null ) || listTasks.isEmpty( ) )
                {
                    _actionService.remove( action.getId( ) );
                }
            }
        }

        return getJspModifyReflexiveAction( request, nIdState );
    }

    /**
     * Get the list of automatic reflexive actions associated with a given state
     * 
     * @param nIdState
     *            The id of the state
     * @return The list of actions associated with the given state.
     */
    private List<Action> getAutomaticReflexiveActionsFromState( int nIdState )
    {
        ActionFilter filter = new ActionFilter( );
        filter.setAutomaticReflexiveAction( true );
        filter.setIdStateBefore( nIdState );

        return _actionService.getListActionByFilter( filter );
    }

    /**
     * Export Workflow as Json
     * 
     * @param request
     */
    public void doExportWorkflow( HttpServletRequest request, HttpServletResponse response )
    {
        int nId = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_WORKFLOW ) );

        if ( nId == -1 )
        {
            return;
        }

        String content;
        try ( PrintWriter writer = response.getWriter( ) )
        {
            content = _workflowJsonService.jsonExportWorkflow( nId );
            Workflow workflow = _workflowService.findByPrimaryKey( nId );

            MVCUtils.addDownloadHeaderToResponse( response, FileUtil.normalizeFileName( workflow.getName( ) ) + ".json", "application/json" );
            writer.write( content );
            writer.flush( );
            writer.close( );
        }
        catch( JsonProcessingException e )
        {
            LOGGER.error( "The workflow {} could not be exported", nId, e );
        }
        catch( IOException e )
        {
            // the browser closed the connection
            LOGGER.debug( "The export of the workflow {} could not be sent: {}", nId, e.getClass( ).getSimpleName( ) );
        }
    }

    public String getConfirmImportWorkflow( HttpServletRequest request )
    {
        // the file is taken only from the import form of the workflow list, with its token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_CONFIRM_IMPORT_WORKFLOW ) )
        {
            _importWorkflowFileData = null;
            return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_STOP );
        }

        // A request that is not a file upload (a plain GET of the URL) carries no file: it is answered like an empty selection
        var importWorkflowFile = ( request instanceof MultipartHttpServletRequest multipartRequest ) ? multipartRequest.getFile( PARAMETER_JSON_FILE ) : null;
        if ( ( importWorkflowFile != null ) && StringUtils.isNotEmpty( importWorkflowFile.getName( ) ) )
        {
            _importWorkflowFileData = importWorkflowFile.get( );
            UrlItem url = new UrlItem( JSP_DO_IMPORT_WORKFLOW );
            url.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_DO_IMPORT_WORKFLOW ) );
            return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_COPY_WORKFLOW, url.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
        }
        UrlItem url = new UrlItem( JSP_MANAGE_WORKFLOW );
        return AdminMessageService.getMessageUrl( request, ERROR_NO_FILE_SELECTED, url.getUrl( ), AdminMessage.TYPE_ERROR );
    }

    public String doImportWorkflow( HttpServletRequest request )
    {
        // the import is confirmed only by the confirmation message of this import, with its token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_DO_IMPORT_WORKFLOW ) )
        {
            _importWorkflowFileData = null;
            return AdminMessageService.getMessageUrl( request, Messages.USER_ACCESS_DENIED, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_STOP );
        }

        try
        {
            if ( _importWorkflowFileData == null )
            {
                // the session was lost since the confirmation: nothing is imported
                return AdminMessageService.getMessageUrl( request, ERROR_NO_FILE_SELECTED, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_ERROR );
            }
            else
            {
                int nIdWorkflow = _workflowJsonService.importWorkflowJson( new String( _importWorkflowFileData, StandardCharsets.UTF_8 ), getLocale( ) );
                logAdminAction( AccessLoggerConstants.EVENT_TYPE_CREATE, "workflow.importWorkflow", Map.of( "id_workflow", nIdWorkflow ) );
            }
        }
        catch( UnknownTaskTypeException e )
        {
            // the administrator gets a message with the type
            LOGGER.debug( "The workflow could not be imported, the file holds a type of task that is not installed" );
            return AdminMessageService.getMessageUrl( request, ERROR_IMPORT_UNKNOWN_TASK_TYPE, new Object [ ] {
                    e.getTaskType( )
            }, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_ERROR );
        }
        catch( JsonProcessingException e )
        {
            // the administrator gets a message; the text of the error can quote the file, it is not written
            LOGGER.debug( "The workflow could not be imported, the file is not valid: {}", e.getClass( ).getSimpleName( ) );
            return AdminMessageService.getMessageUrl( request, ERROR_IMPORT_INVALID_FILE, JSP_MANAGE_WORKFLOW, AdminMessage.TYPE_ERROR );
        }
        finally
        {
            _importWorkflowFileData = null;
        }
        return getJspManageWorkflow( request );
    }
}

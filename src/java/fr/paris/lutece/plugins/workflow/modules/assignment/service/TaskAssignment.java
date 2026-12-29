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
package fr.paris.lutece.plugins.workflow.modules.assignment.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import fr.paris.lutece.plugins.workflow.modules.assignment.business.AssignmentHistory;
import fr.paris.lutece.plugins.workflow.modules.assignment.business.TaskAssignmentConfig;
import fr.paris.lutece.plugins.workflow.modules.assignment.business.WorkgroupConfig;
import fr.paris.lutece.plugins.workflow.modules.comment.business.TaskCommentConfig;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceWorkflow;
import fr.paris.lutece.plugins.workflowcore.service.config.ITaskConfigService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceWorkflowService;
import fr.paris.lutece.plugins.workflowcore.service.task.Task;
import fr.paris.lutece.portal.business.mailinglist.Recipient;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AdminUserService;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.mail.MailService;
import fr.paris.lutece.portal.service.mailinglist.AdminMailingListService;
import fr.paris.lutece.portal.service.editor.RichTextContentService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.util.html.HtmlTemplate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import jakarta.servlet.http.HttpServletRequest;

/**
 *
 * TaskAssignment
 *
 */
@Dependent
@Named( "workflow.taskAssignment" )
public class TaskAssignment extends Task
{
    private static final Logger LOGGER = LogManager.getLogger( );
    // TEMPLATE
    private static final String TEMPLATE_TASK_NOTIFICATION_MAIL = "admin/plugins/workflow/modules/notification/task_notification_mail.html";

    // PARAMETER
    private static final String PARAMETER_WORKGROUPS = "workgroups";

    // MARK
    private static final String MARK_MESSAGE = "message";

    // PROPERTIES
    private static final String PROPERTY_MAIL_SENDER_NAME = "module.workflow.assignment.task_assignment_config.mailSenderName";

    // BEANS
    private static final String BEAN_COMMENT_CONFIG_SERVICE = "workflow.taskCommentConfigService";
    @Inject
    @Named( BEAN_COMMENT_CONFIG_SERVICE )
    private ITaskConfigService _taskCommentConfigService;
    @Inject
    private IAssignmentHistoryService _assignmentHistoryService;
    @Inject
    @Named( TaskAssignmentConfigService.BEAN_SERVICE )
    private ITaskConfigService _taskAssignmentConfigService;
    @Inject
    private IWorkgroupConfigService _workgroupConfigService;
    @Inject
    private IResourceHistoryService _resourceHistoryService;
    @Inject
    private IResourceWorkflowService _resourceWorkflowService;
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void init( )
    {
        // Do nothing
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void processTask( int nIdResourceHistory, HttpServletRequest request, Locale locale )
    {
        String [ ] tabWorkgroups = ( request == null ) ? null : request.getParameterValues( PARAMETER_WORKGROUPS + "_" + this.getId( ) );
        if ( tabWorkgroups == null )
        {
            // automatic action, or no workgroup in the form of the task: the workgroups of the resource are kept
            LOGGER.warn( "Workflow task {}: no workgroup is given, the resource of the history {} is not assigned", getId( ), nIdResourceHistory );
            return;
        }
        AdminUser admin = AdminUserService.getAdminUser( request );
        List<String> listWorkgroup = new ArrayList<>( );
        TaskAssignmentConfig config = _taskAssignmentConfigService.findByPrimaryKey( this.getId( ) );

        for ( int i = 0; i < tabWorkgroups.length; i++ )
        {
            listWorkgroup.add( tabWorkgroups [i] );

            // add history
            AssignmentHistory history = new AssignmentHistory( );
            history.setIdResourceHistory( nIdResourceHistory );
            history.setIdTask( this.getId( ) );
            history.setWorkgroup( tabWorkgroups [i] );
            _assignmentHistoryService.create( history, WorkflowUtils.getPlugin( ) );

            if ( config != null && config.isNotify( ) )
            {
                notifyUser( config, tabWorkgroups [i], admin, locale );
            }
        }

        // update resource workflow
        ResourceHistory resourceHistory = _resourceHistoryService.findByPrimaryKey( nIdResourceHistory );
        ResourceWorkflow resourceWorkflow = _resourceWorkflowService.findByPrimaryKey( resourceHistory.getIdResource( ), resourceHistory.getResourceType( ),
                resourceHistory.getWorkflow( ).getId( ) );
        resourceWorkflow.setWorkgroups( listWorkgroup );
        _resourceWorkflowService.update( resourceWorkflow );
    }

    private void notifyUser( TaskAssignmentConfig config, String workgroup, AdminUser admin, Locale locale )
    {
        WorkgroupConfig workgroupConfig = _workgroupConfigService.findByPrimaryKey( this.getId( ), workgroup, WorkflowUtils.getPlugin( ) );

        if ( ( workgroupConfig != null ) && ( workgroupConfig.getIdMailingList( ) != WorkflowUtils.CONSTANT_ID_NULL ) )
        {
            Collection<Recipient> listRecipients = AdminMailingListService.getRecipients( workgroupConfig.getIdMailingList( ) );

            String strSenderEmail = MailService.getNoReplyEmail( );

            Map<String, Object> model = new HashMap<>( );
            model.put( MARK_MESSAGE, RichTextContentService.getMarkup( config.getMessage( ) ) );

            HtmlTemplate t = AppTemplateService.getTemplate( TEMPLATE_TASK_NOTIFICATION_MAIL, locale, model );

            // Send Mail
            for ( Recipient recipient : listRecipients )
            {
                String strSenderName = I18nService.getLocalizedString( PROPERTY_MAIL_SENDER_NAME, locale );
                if ( config.isUseUserName( ) && ( admin != null ) )
                {
                    // "Use the user's name as the sender": the user who runs the action
                    MailService.sendMailHtml( recipient.getEmail( ), admin.getFirstName( ) + " " + admin.getLastName( ), admin.getEmail( ),
                            config.getSubject( ), t.getHtml( ) );
                }
                else
                {
                    MailService.sendMailHtml( recipient.getEmail( ), strSenderName, strSenderEmail, config.getSubject( ), t.getHtml( ) );
                }
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void doRemoveConfig( )
    {
        // remove config
        _taskAssignmentConfigService.remove( this.getId( ) );
        // remove task information
        _assignmentHistoryService.removeByTask( this.getId( ), WorkflowUtils.getPlugin( ) );
        _workgroupConfigService.removeByTask( this.getId( ), WorkflowUtils.getPlugin( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void doRemoveTaskInformation( int nIdHistory )
    {
        _assignmentHistoryService.removeByHistory( nIdHistory, this.getId( ), WorkflowUtils.getPlugin( ) );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTitle( Locale locale )
    {
        TaskAssignmentConfig config = _taskAssignmentConfigService.findByPrimaryKey( this.getId( ) );

        if ( config != null )
        {
            return config.getTitle( );
        }

        return WorkflowUtils.EMPTY_STRING;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Map<String, String> getTaskFormEntries( Locale locale )
    {
        Map<String, String> mapEntriesForm = null;
        TaskCommentConfig config = _taskCommentConfigService.findByPrimaryKey( this.getId( ) );

        if ( config != null )
        {
            mapEntriesForm = new HashMap<>( );
            mapEntriesForm.put( PARAMETER_WORKGROUPS + "_" + this.getId( ), config.getTitle( ) );
        }

        return mapEntriesForm;
    }
}

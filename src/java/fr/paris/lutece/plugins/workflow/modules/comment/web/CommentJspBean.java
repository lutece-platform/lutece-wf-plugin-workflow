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
package fr.paris.lutece.plugins.workflow.modules.comment.web;

import fr.paris.lutece.api.user.User;
import fr.paris.lutece.plugins.workflow.modules.comment.business.CommentValue;
import fr.paris.lutece.plugins.workflow.modules.comment.service.CommentResourceIdService;
import fr.paris.lutece.plugins.workflow.modules.comment.service.ICommentValueService;
import fr.paris.lutece.plugins.workflow.service.WorkflowProvider;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.resource.ResourceHistory;
import fr.paris.lutece.plugins.workflowcore.service.resource.IResourceHistoryService;
import fr.paris.lutece.plugins.workflowcore.service.task.ITask;
import fr.paris.lutece.plugins.workflowcore.service.task.ITaskService;
import fr.paris.lutece.plugins.workflowcore.web.task.ITaskComponentManager;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.admin.AdminUserService;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.rbac.RBACService;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.portal.service.util.AppPathService;
import fr.paris.lutece.portal.util.mvc.admin.MVCAdminJspBean;
import fr.paris.lutece.util.http.SecurityUtil;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.StringUtils;

/**
 * Controller for Comments
 *
 */
@RequestScoped
@Named( "workflow_commentJspBean" )
public class CommentJspBean extends MVCAdminJspBean
{
    /**
     * Generated serial id
     */
    private static final long serialVersionUID = 5300419950066235152L;

    // Parameters
    private static final String PARAMETER_ID_HISTORY = "id_history";
    private static final String PARAMETER_ID_TASK = "id_task";
    private static final String PARAMETER_RETURN_URL = "return_url";

    // JSPs
    private static final String JSP_DO_REMOVE_COMMENT = "jsp/admin/plugins/workflow/modules/comment/DoRemoveComment.jsp";

    // Messages
    private static final String MESSAGE_CONFIRM_REMOVE_COMMENT = "module.workflow.comment.message.confirm_remove_comment";
    private static final String MESSAGE_COMMENT_NOT_FOUND = "module.workflow.comment.message.comment_not_found";

    // Other constants
    private static final String PARAMETER_ENCODING = "UTF-8";
    private static final String METHOD_POST = "POST";

    // Services
    @Inject
    private ICommentValueService _commentValueService;
    @Inject
    private IResourceHistoryService _resourceHistoryService;
    @Inject
    private ITaskService _taskService;
    @Inject
    private ITaskComponentManager _taskComponentManager;
    @Inject
    private WorkflowProvider _workflowProvider;

    /**
     * Gets the confirmation page to remove a comment
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             the {@link AccessDeniedException}
     * @return the confirmation page to remove the comment
     * @throws UnsupportedEncodingException
     *             if there is an exception during the encoding of the return_url parameter
     */
    public String getConfirmRemoveComment( HttpServletRequest request ) throws AccessDeniedException, UnsupportedEncodingException
    {
        checkUserAuthorizedOnResource( request );

        if ( findCommentValue( request ) == null )
        {
            // already deleted (page of the browser history, second tab)
            return AdminMessageService.getMessageUrl( request, MESSAGE_COMMENT_NOT_FOUND, AdminMessage.TYPE_STOP );
        }

        if ( !canDeleteComment( request ) )
        {
            throw new AccessDeniedException( "The connected user is not allowed to delete this comment" );
        }

        String strIdHistory = request.getParameter( PARAMETER_ID_HISTORY );
        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        String strReturnUrl = getSafeReturnUrl( request, request.getParameter( PARAMETER_RETURN_URL ) );

        Map<String, Object> parameters = new HashMap<>( );
        parameters.put( PARAMETER_ID_HISTORY, strIdHistory );
        parameters.put( PARAMETER_ID_TASK, strIdTask );
        parameters.put( PARAMETER_RETURN_URL, URLEncoder.encode( strReturnUrl, PARAMETER_ENCODING ) );
        parameters.put( SecurityTokenService.PARAMETER_TOKEN, getSecurityTokenService( ).getToken( request, JSP_DO_REMOVE_COMMENT ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_COMMENT, null, null, JSP_DO_REMOVE_COMMENT, null, AdminMessage.TYPE_CONFIRMATION,
                parameters );
    }

    /**
     * Removes a comment
     *
     * @param request
     *            The HTTP request
     * @throws AccessDeniedException
     *             if the request is not posted with a valid security token or if the user is not allowed to delete the comment
     * @return The URL to go after performing the action
     * @throws UnsupportedEncodingException
     *             if there is an exception during the decoding of the return_url parameter
     */
    public String doRemoveComment( HttpServletRequest request ) throws AccessDeniedException, UnsupportedEncodingException
    {
        if ( !METHOD_POST.equalsIgnoreCase( request.getMethod( ) ) || !getSecurityTokenService( ).validate( request, JSP_DO_REMOVE_COMMENT ) )
        {
            throw new AccessDeniedException( ERROR_INVALID_TOKEN );
        }

        checkUserAuthorizedOnResource( request );

        if ( findCommentValue( request ) == null )
        {
            return AdminMessageService.getMessageUrl( request, MESSAGE_COMMENT_NOT_FOUND, AdminMessage.TYPE_STOP );
        }

        if ( !canDeleteComment( request ) )
        {
            throw new AccessDeniedException( "The connected user is not allowed to delete this comment" );
        }

        String strIdHistory = request.getParameter( PARAMETER_ID_HISTORY );
        int nIdHistory = WorkflowUtils.convertStringToInt( strIdHistory );
        String strIdTask = request.getParameter( PARAMETER_ID_TASK );
        int nIdTask = WorkflowUtils.convertStringToInt( strIdTask );

        _commentValueService.removeByHistory( nIdHistory, nIdTask, WorkflowUtils.getPlugin( ) );

        // Remove history if no other task information to display
        ResourceHistory resourceHistory = _resourceHistoryService.findByPrimaryKey( nIdHistory );

        if ( resourceHistory == null )
        {
            String strReturnUrl = request.getParameter( PARAMETER_RETURN_URL );

            return getSafeReturnUrl( request, ( strReturnUrl != null ) ? URLDecoder.decode( strReturnUrl, PARAMETER_ENCODING ) : null );
        }

        List<ITask> listActionTasks = _taskService.getListTaskByIdAction( resourceHistory.getAction( ).getId( ), request.getLocale( ) );

        Iterator<ITask> iterator = listActionTasks.iterator( );
        boolean informationToDisplay = false;
        while ( iterator.hasNext( ) )
        {
            ITask task = iterator.next( );

            String strTaskinformation = _taskComponentManager.getDisplayTaskInformation( resourceHistory.getId( ), request, request.getLocale( ), task );
            if ( !StringUtils.isEmpty( strTaskinformation ) )
            {
                informationToDisplay = true;
                break;
            }
        }

        if ( !informationToDisplay )
        {
            // Does the action resource should really be deleted if no information is displayed in history ?
            for ( ITask actionTask : listActionTasks )
            {
                actionTask.doRemoveTaskInformation( nIdHistory );
            }
            _resourceHistoryService.remove( nIdHistory );
        }

        String strReturnUrl = request.getParameter( PARAMETER_RETURN_URL );

        return getSafeReturnUrl( request, ( strReturnUrl != null ) ? URLDecoder.decode( strReturnUrl, PARAMETER_ENCODING ) : null );
    }

    /**
     * Gets the return URL if it stays in the application, the admin home page otherwise (no open redirect)
     * 
     * @param request
     *            the request
     * @param strReturnUrl
     *            the return URL given in the request
     * @return the return URL, or the admin home page if it is blank or leaves the application
     */
    String getSafeReturnUrl( HttpServletRequest request, String strReturnUrl )
    {
        if ( StringUtils.isBlank( strReturnUrl ) || !SecurityUtil.isInternalRedirectUrlSafe( strReturnUrl, request ) )
        {
            return AppPathService.getBaseUrl( request ) + AppPathService.getAdminMenuUrl( );
        }

        return strReturnUrl;
    }

    /**
     * Checks that the connected agent may see the resource of an existing history line in its workflow: the permission to view the state of the
     * resource and, when the state requires it, one of its workgroups (as for its actions). A history line that no longer exists (comment already
     * deleted with it) is let through, for the message of the caller.
     *
     * @param request
     *            the request
     * @throws AccessDeniedException
     *             if the agent may not see the resource of the history line
     */
    private void checkUserAuthorizedOnResource( HttpServletRequest request ) throws AccessDeniedException
    {
        int nIdHistory = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_HISTORY ) );
        ResourceHistory resourceHistory = ( nIdHistory > 0 ) ? _resourceHistoryService.findByPrimaryKey( nIdHistory ) : null;

        if ( resourceHistory == null )
        {
            return;
        }

        AdminUser user = AdminUserService.getAdminUser( request );

        if ( resourceHistory.getWorkflow( ) == null || user == null || !_workflowProvider.isAuthorized( resourceHistory.getIdResource( ),
                resourceHistory.getResourceType( ), resourceHistory.getWorkflow( ).getId( ), (User) user ) )
        {
            throw new AccessDeniedException( "The connected user is not allowed to delete this comment" );
        }
    }

    /**
     * Tests whether the comment can be delete or not
     * 
     * @param request
     *            the request
     * @return {@code true} if the comment can be deleted, {@code false} otherwise
     */
    private boolean canDeleteComment( HttpServletRequest request )
    {
        String strIdHistory = request.getParameter( PARAMETER_ID_HISTORY );
        int nIdHistory = WorkflowUtils.convertStringToInt( strIdHistory );
        AdminUser userConnected = AdminUserService.getAdminUser( request );

        CommentValue commentValue = findCommentValue( request );

        boolean bHasPermissionDeletion = RBACService.isAuthorized( commentValue, CommentResourceIdService.PERMISSION_DELETE, (User) userConnected );
        boolean bIsOwner = _commentValueService.isOwner( nIdHistory, userConnected );

        return bHasPermissionDeletion || bIsOwner;
    }

    /**
     * Finds the comment designated by the request
     * 
     * @param request
     *            the request
     * @return the comment, or null if it does not exist (any more)
     */
    private CommentValue findCommentValue( HttpServletRequest request )
    {
        int nIdHistory = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_HISTORY ) );
        int nIdTask = WorkflowUtils.convertStringToInt( request.getParameter( PARAMETER_ID_TASK ) );

        return _commentValueService.findByPrimaryKey( nIdHistory, nIdTask, WorkflowUtils.getPlugin( ) );
    }
}

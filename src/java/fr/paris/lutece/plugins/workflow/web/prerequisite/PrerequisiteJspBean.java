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
package fr.paris.lutece.plugins.workflow.web.prerequisite;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;

import fr.paris.lutece.plugins.workflow.web.RequestWithoutProperty;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.IPrerequisiteConfig;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.Prerequisite;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IAutomaticActionPrerequisiteService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IPrerequisiteManagementService;
import fr.paris.lutece.plugins.workflowcore.service.workflow.IWorkflowService;
import fr.paris.lutece.api.user.User;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.message.AdminMessage;
import fr.paris.lutece.portal.service.message.AdminMessageService;
import fr.paris.lutece.portal.service.security.SecurityTokenService;
import fr.paris.lutece.portal.service.template.AppTemplateService;
import fr.paris.lutece.portal.service.template.HtmlMarkup;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import fr.paris.lutece.portal.service.util.AppPathService;
import fr.paris.lutece.portal.service.workgroup.AdminWorkgroupService;
import fr.paris.lutece.portal.web.admin.PluginAdminPageJspBean;
import fr.paris.lutece.util.bean.BeanUtil;
import fr.paris.lutece.util.html.HtmlTemplate;
import fr.paris.lutece.util.url.UrlItem;

/**
 * JspBean to manage prerequisite of automatic actions
 */
@RequestScoped
@Named
public class PrerequisiteJspBean extends PluginAdminPageJspBean
{
    private static final Logger LOGGER = LogManager.getLogger( );
    private static final String PROPERTY_ID_PREREQUISITE = "idPrerequisite";
    private static final long serialVersionUID = 2375784363589766595L;
    private static final String MESSAGE_CONFIRM_REMOVE_PREREQUISITE = "workflow.modify_action.manage_prerequisite.confirmRemovePrerequisite";
    private static final String MARK_PREREQUISITE_TYPE = "prerequisite_type";
    private static final String MARK_ID_ACTION = "id_action";
    private static final String MARK_ACTION = "action";
    private static final String MARK_WORKFLOW = "workflow";
    private static final String MARK_CONTENT = "content";
    private static final String MARK_ERRORS = "errors";
    private static final String MARK_ID_PREREQUISITE = "id_prerequisite";
    private static final String MARK_CANCEL = "cancel";
    private static final String TEMPLATE_CREATE_MODIFY_PREREQUISITE = "admin/plugins/workflow/create_modify_prerequisite.html";
    private static final String JSP_URL_MODIFY_ACTION = "jsp/admin/plugins/workflow/ModifyAction.jsp";
    private static final String PARAMETER_PANE = "pane";
    private static final String PANE_PREREQUISITES = "pane-prerequisites";
    private static final String JSP_URL_MANAGE_WORKFLOW = "jsp/admin/plugins/workflow/ManageWorkflow.jsp";
    private static final String JSP_URL_CREATE_PREREQUISITE = "jsp/admin/plugins/workflow/prerequisite/GetCreatePrerequisite.jsp";
    private static final String JSP_URL_MODIFY_PREREQUISITE = "jsp/admin/plugins/workflow/prerequisite/GetModifyPrerequisite.jsp";
    private static final String JSP_URL_DO_REMOVE_PREREQUISITE = "jsp/admin/plugins/workflow/prerequisite/DoRemovePrerequisite.jsp";
    private static final String SESSION_ERRORS = "workflow.prerequisite.session.errors";
    private static final String SESSION_CONFIG = "workflow.prerequisite.session.config";
    @Inject
    private IPrerequisiteManagementService _prerequisiteManagementService;
    @Inject
    private IActionService _actionService;
    @Inject
    private IWorkflowService _workflowService;

    /**
     * {@inheritDoc}. The action designated by the request must belong to a workflow of a workgroup of the user, and the prerequisite designated by
     * the request to that action, as the screens of the workflow require (WorkflowJspBean.init)
     */
    @Override
    public void init( HttpServletRequest request, String strRight ) throws AccessDeniedException
    {
        super.init( request, strRight );

        int nIdAction = parseId( request.getParameter( MARK_ID_ACTION ) );

        if ( nIdAction > 0 )
        {
            Action action = _actionService.findByPrimaryKey( nIdAction );
            Workflow workflow = ( action != null && action.getWorkflow( ) != null ) ? _workflowService.findByPrimaryKey( action.getWorkflow( ).getId( ) )
                    : null;

            if ( workflow != null && !AdminWorkgroupService.isAuthorized( workflow, (User) getUser( ) ) )
            {
                throw new AccessDeniedException( "The user is not allowed to manage the workflow of ID " + workflow.getId( ) );
            }
        }

        int nIdPrerequisite = parseId( request.getParameter( MARK_ID_PREREQUISITE ) );

        if ( nIdPrerequisite > 0 )
        {
            Prerequisite prerequisite = _prerequisiteManagementService.findPrerequisite( nIdPrerequisite );

            if ( prerequisite != null && prerequisite.getIdAction( ) != nIdAction )
            {
                throw new AccessDeniedException( "The prerequisite " + nIdPrerequisite + " does not belong to the action " + nIdAction );
            }
        }
    }

    /**
     * Reads an identifier as the screens read it (Integer.parseInt)
     *
     * @param strValue
     *            the value of the parameter
     * @return the identifier, or -1
     */
    private static int parseId( String strValue )
    {
        try
        {
            return ( strValue == null ) ? -1 : Integer.parseInt( strValue );
        }
        catch( NumberFormatException e )
        {
            return -1;
        }
    }

    /**
     * Creates a new prerequisite. If the prerequisite needs to display a configuration form, then the form is returned. Otherwise, redirects the user to the
     * action management screen.
     * 
     * @param request
     *            The request
     * @param response
     *            The response
     * @return The HTML content to display, or null if the reponse has been redirected
     */
    public String getCreatePrerequisite( HttpServletRequest request, HttpServletResponse response )
    {
        String strPrerequisiteType = request.getParameter( MARK_PREREQUISITE_TYPE );
        int nIdAction = Integer.parseInt( request.getParameter( MARK_ID_ACTION ) );

        IAutomaticActionPrerequisiteService service = _prerequisiteManagementService.getPrerequisiteService( strPrerequisiteType );

        if ( !service.hasConfiguration( ) )
        {
            // the creation is written at once: only when posted by the form of the action screen, with its token
            if ( !"POST".equalsIgnoreCase( request.getMethod( ) )
                    || !SecurityTokenService.getInstance( ).validate( request, JSP_URL_CREATE_PREREQUISITE ) )
            {
                LOGGER.debug( "Prerequisite not created: request without the token of the action screen" );
                redirect( response, getJspModifyActionPrerequisites( request, nIdAction ) );
                return null;
            }

            Prerequisite prerequisite = new Prerequisite( );
            prerequisite.setIdAction( nIdAction );
            prerequisite.setPrerequisiteType( strPrerequisiteType );
            _prerequisiteManagementService.createPrerequisite( prerequisite );

            try
            {
                response.sendRedirect( getJspModifyActionPrerequisites( request, nIdAction ) );
            }
            catch( IOException e )
            {
                LOGGER.debug( "The redirection was not sent", e );
            }

            return null;
        }

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_PREREQUISITE_TYPE, strPrerequisiteType );
        model.put( MARK_ID_ACTION, nIdAction );
        putWorkflowContext( model, nIdAction );

        Set<ConstraintViolation<IPrerequisiteConfig>> listErrors = (Set<ConstraintViolation<IPrerequisiteConfig>>) request.getSession( )
                .getAttribute( SESSION_ERRORS );
        IPrerequisiteConfig config;

        if ( listErrors != null )
        {
            model.put( MARK_ERRORS, listErrors );
            request.getSession( ).removeAttribute( SESSION_ERRORS );
            config = (IPrerequisiteConfig) request.getSession( ).getAttribute( SESSION_CONFIG );
            request.getSession( ).removeAttribute( SESSION_CONFIG );
        }
        else
        {
            config = service.getEmptyConfiguration( );
        }

        config.setPrerequisiteType( strPrerequisiteType );

        String strContent = service.getConfigHtml( config, request, getLocale( ) );
        model.put( MARK_CONTENT, HtmlMarkup.of( strContent ) );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_CREATE_MODIFY_PREREQUISITE ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_MODIFY_PREREQUISITE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Do create a prerequisite
     * 
     * @param request
     *            The request
     * @return The next URL to redirect to
     * @throws AccessDeniedException 
     */
    public String doCreatePrerequisite( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_CREATE_MODIFY_PREREQUISITE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        String strPrerequisiteType = request.getParameter( MARK_PREREQUISITE_TYPE );
        int nIdAction = Integer.parseInt( request.getParameter( MARK_ID_ACTION ) );

        if ( StringUtils.isEmpty( request.getParameter( MARK_CANCEL ) ) )
        {
            IAutomaticActionPrerequisiteService service = _prerequisiteManagementService.getPrerequisiteService( strPrerequisiteType );

            if ( service != null )
            {
                IPrerequisiteConfig config = service.getEmptyConfiguration( );

                if ( config != null )
                {
                    // without idPrerequisite: set after the creation, and an indexed form would make the population fail
                    BeanUtil.populate( config, RequestWithoutProperty.of( request, PROPERTY_ID_PREREQUISITE ) );

                    Set<ConstraintViolation<IPrerequisiteConfig>> listErrors = validate( config );

                    if ( CollectionUtils.isNotEmpty( listErrors ) )
                    {
                        request.getSession( ).setAttribute( SESSION_ERRORS, listErrors );
                        request.getSession( ).setAttribute( SESSION_CONFIG, config );

                        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_URL_CREATE_PREREQUISITE );
                        url.addParameter( MARK_ID_ACTION, nIdAction );
                        url.addParameter( MARK_PREREQUISITE_TYPE, strPrerequisiteType );

                        return url.getUrl( );
                    }
                }

                Prerequisite prerequisite = new Prerequisite( );
                prerequisite.setIdAction( nIdAction );
                prerequisite.setPrerequisiteType( strPrerequisiteType );

                _prerequisiteManagementService.createPrerequisite( prerequisite );

                if ( config != null )
                {
                    config.setIdPrerequisite( prerequisite.getIdPrerequisite( ) );
                    _prerequisiteManagementService.createPrerequisiteConfiguration( config, service );
                }
            }
        }

        return getJspModifyActionPrerequisites( request, nIdAction );
    }

    /**
     * Get the page to modify a prerequisite configuration
     * 
     * @param request
     *            the request
     * @param response
     *            the response
     * @return the HTML content to display, or null if the response has been redirected
     */
    public String getModifyPrerequisite( HttpServletRequest request, HttpServletResponse response )
    {
        int nIdAction = Integer.parseInt( request.getParameter( MARK_ID_ACTION ) );
        int nIdPrerequisite = Integer.parseInt( request.getParameter( MARK_ID_PREREQUISITE ) );
        Prerequisite prerequisite = _prerequisiteManagementService.findPrerequisite( nIdPrerequisite );

        IAutomaticActionPrerequisiteService service = _prerequisiteManagementService.getPrerequisiteService( prerequisite.getPrerequisiteType( ) );

        if ( !service.hasConfiguration( ) )
        {
            try
            {
                response.sendRedirect( getJspModifyActionPrerequisites( request, nIdAction ) );
            }
            catch( IOException e )
            {
                LOGGER.debug( "The redirection was not sent", e );
            }

            return null;
        }

        IPrerequisiteConfig config;

        Map<String, Object> model = new HashMap<>( );
        model.put( MARK_PREREQUISITE_TYPE, prerequisite.getPrerequisiteType( ) );
        model.put( MARK_ID_ACTION, nIdAction );
        putWorkflowContext( model, nIdAction );
        model.put( MARK_ID_PREREQUISITE, nIdPrerequisite );

        Set<ConstraintViolation<IPrerequisiteConfig>> listErrors = (Set<ConstraintViolation<IPrerequisiteConfig>>) request.getSession( )
                .getAttribute( SESSION_ERRORS );

        if ( listErrors != null )
        {
            model.put( MARK_ERRORS, listErrors );
            request.getSession( ).removeAttribute( SESSION_ERRORS );
            config = (IPrerequisiteConfig) request.getSession( ).getAttribute( SESSION_CONFIG );
            request.getSession( ).removeAttribute( SESSION_CONFIG );
        }
        else
        {
            config = _prerequisiteManagementService.getPrerequisiteConfiguration( nIdPrerequisite, service );
        }

        if ( config == null )
        {
            config = service.getEmptyConfiguration( );
        }

        config.setIdPrerequisite( nIdPrerequisite );
        config.setPrerequisiteType( prerequisite.getPrerequisiteType( ) );

        String strContent = service.getConfigHtml( config, request, getLocale( ) );
        model.put( MARK_CONTENT, HtmlMarkup.of( strContent ) );
        model.put( SecurityTokenService.MARK_TOKEN , SecurityTokenService.getInstance( ).getToken( request, TEMPLATE_CREATE_MODIFY_PREREQUISITE ) );

        HtmlTemplate template = AppTemplateService.getTemplate( TEMPLATE_CREATE_MODIFY_PREREQUISITE, getLocale( ), model );

        return getAdminPage( template.getHtml( ) );
    }

    /**
     * Do modify a prerequisite configuration
     * 
     * @param request
     *            The request
     * @return The next URL to redirect to
     * @throws AccessDeniedException 
     */
    public String doModifyPrerequisite( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, TEMPLATE_CREATE_MODIFY_PREREQUISITE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        int nIdAction = Integer.parseInt( request.getParameter( MARK_ID_ACTION ) );

        if ( StringUtils.isEmpty( request.getParameter( MARK_CANCEL ) ) )
        {
            int nIdPrerequisite = Integer.parseInt( request.getParameter( MARK_ID_PREREQUISITE ) );
            Prerequisite prerequisite = _prerequisiteManagementService.findPrerequisite( nIdPrerequisite );
            IAutomaticActionPrerequisiteService service = _prerequisiteManagementService.getPrerequisiteService( prerequisite.getPrerequisiteType( ) );

            IPrerequisiteConfig config = _prerequisiteManagementService.getPrerequisiteConfiguration( nIdPrerequisite, service );

            if ( config == null )
            {
                config = service.getEmptyConfiguration( );
                config.setIdPrerequisite( nIdPrerequisite );
                config.setPrerequisiteType( prerequisite.getPrerequisiteType( ) );
                _prerequisiteManagementService.createPrerequisiteConfiguration( config, service );
            }

            // without idPrerequisite: an indexed form (idPrerequisite[0], id_prerequisite(x)) would make the population fail
            BeanUtil.populate( config, RequestWithoutProperty.of( request, PROPERTY_ID_PREREQUISITE ) );
            // the configuration saved is the one of the prerequisite checked by init, whatever the parameters (idPrerequisite, id__prerequisite...)
            config.setIdPrerequisite( nIdPrerequisite );
            config.setPrerequisiteType( prerequisite.getPrerequisiteType( ) );

            Set<ConstraintViolation<IPrerequisiteConfig>> listErrors = validate( config );

            if ( CollectionUtils.isNotEmpty( listErrors ) )
            {
                request.getSession( ).setAttribute( SESSION_ERRORS, listErrors );
                request.getSession( ).setAttribute( SESSION_CONFIG, config );

                UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_URL_MODIFY_PREREQUISITE );
                url.addParameter( MARK_ID_ACTION, nIdAction );
                url.addParameter( MARK_PREREQUISITE_TYPE, prerequisite.getPrerequisiteType( ) );
                url.addParameter( MARK_ID_PREREQUISITE, nIdPrerequisite );

                return url.getUrl( );
            }

            _prerequisiteManagementService.updatePrerequisiteConfiguration( config, service );
        }

        return getJspModifyActionPrerequisites( request, nIdAction );
    }

    /**
     * Get a confirmation message before removing a prerequisite
     * 
     * @param request
     *            The request
     * @return The next URL to redirect to
     */
    public String getConfirmRemovePrerequisite( HttpServletRequest request )
    {
        int nIdAction = NumberUtils.toInt( request.getParameter( MARK_ID_ACTION ), NumberUtils.INTEGER_MINUS_ONE );
        int nIdPrerequisite = NumberUtils.toInt( request.getParameter( MARK_ID_PREREQUISITE ), NumberUtils.INTEGER_MINUS_ONE );

        if ( nIdAction <= 0 || nIdPrerequisite <= 0 )
        {
            return AppPathService.getBaseUrl( request ) + JSP_URL_MANAGE_WORKFLOW;
        }

        UrlItem urlItem = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_URL_DO_REMOVE_PREREQUISITE );
        urlItem.addParameter( MARK_ID_ACTION, nIdAction );
        urlItem.addParameter( MARK_ID_PREREQUISITE, nIdPrerequisite );
        urlItem.addParameter( SecurityTokenService.PARAMETER_TOKEN, SecurityTokenService.getInstance( ).getToken( request, JSP_URL_DO_REMOVE_PREREQUISITE ) );

        return AdminMessageService.getMessageUrl( request, MESSAGE_CONFIRM_REMOVE_PREREQUISITE, urlItem.getUrl( ), AdminMessage.TYPE_CONFIRMATION );
    }

    /**
     * Do remove a prerequisite
     * 
     * @param request
     *            the request
     * @return the next URL to redirect to
     * @throws AccessDeniedException 
     */
    public String doRemovePrerequisite( HttpServletRequest request ) throws AccessDeniedException
    {
        // Control the validity of the CSRF Token
        if ( !SecurityTokenService.getInstance( ).validate( request, JSP_URL_DO_REMOVE_PREREQUISITE ) )
        {
            throw new AccessDeniedException( I18nService.getLocalizedString( WorkflowUtils.MESSAGE_ERROR_INVALID_SECURITY_TOKEN, getLocale( ) ) );
        }

        int nIdAction = NumberUtils.toInt( request.getParameter( MARK_ID_ACTION ), NumberUtils.INTEGER_MINUS_ONE );
        int nIdPrerequisite = NumberUtils.toInt( request.getParameter( MARK_ID_PREREQUISITE ), NumberUtils.INTEGER_MINUS_ONE );

        if ( nIdAction <= 0 || nIdPrerequisite <= 0 )
        {
            return AppPathService.getBaseUrl( request ) + JSP_URL_MANAGE_WORKFLOW;
        }

        _prerequisiteManagementService.deletePrerequisite( nIdPrerequisite );

        return getJspModifyActionPrerequisites( request, nIdAction );
    }

    /**
     * Put in the model the action of the prerequisite and its workflow, displayed in the page breadcrumb
     * 
     * @param model
     *            The model of the page
     * @param nIdAction
     *            The id of the action of the prerequisite
     */
    private static void redirect( HttpServletResponse response, String strUrl )
    {
        try
        {
            response.sendRedirect( strUrl );
        }
        catch( IOException e )
        {
            LOGGER.debug( "The redirection was not sent", e );
        }
    }

    private void putWorkflowContext( Map<String, Object> model, int nIdAction )
    {
        Action action = _actionService.findByPrimaryKey( nIdAction );

        if ( action != null )
        {
            model.put( MARK_ACTION, action );
            model.put( MARK_WORKFLOW, _workflowService.findByPrimaryKey( action.getWorkflow( ).getId( ) ) );
        }
    }

    /**
     * Return the URL of the prerequisites tab of the action screen
     * 
     * @param request
     *            The HTTP request
     * @param nIdAction
     *            The id of the action
     * @return the URL of the prerequisites tab
     */
    private String getJspModifyActionPrerequisites( HttpServletRequest request, int nIdAction )
    {
        UrlItem url = new UrlItem( AppPathService.getBaseUrl( request ) + JSP_URL_MODIFY_ACTION );
        url.addParameter( MARK_ID_ACTION, nIdAction );
        url.addParameter( PARAMETER_PANE, PANE_PREREQUISITES );

        return url.getUrl( );
    }
}

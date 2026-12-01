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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.workflow.modules.duration.business.PrerequisiteDurationConfig;
import fr.paris.lutece.plugins.workflow.utils.WorkflowUtils;
import fr.paris.lutece.plugins.workflow.web.WorkflowJspBean;
import fr.paris.lutece.plugins.workflowcore.business.action.Action;
import fr.paris.lutece.plugins.workflowcore.business.icon.IIconDAO;
import fr.paris.lutece.plugins.workflowcore.business.icon.Icon;
import fr.paris.lutece.plugins.workflowcore.business.prerequisite.Prerequisite;
import fr.paris.lutece.plugins.workflowcore.business.state.IStateDAO;
import fr.paris.lutece.plugins.workflowcore.business.state.State;
import fr.paris.lutece.plugins.workflowcore.business.workflow.IWorkflowDAO;
import fr.paris.lutece.plugins.workflowcore.business.workflow.Workflow;
import fr.paris.lutece.plugins.workflowcore.service.action.IActionService;
import fr.paris.lutece.plugins.workflowcore.service.prerequisite.IPrerequisiteManagementService;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.portal.service.admin.AccessDeniedException;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;
import jakarta.inject.Inject;

/**
 * The prerequisite screens act only on an action of a workflow of a workgroup of the user, and on a prerequisite of that action (W03-1)
 */
public class PrerequisiteJspBeanWorkgroupTest extends LuteceTestCase
{
    @Inject
    private PrerequisiteJspBean _bean;
    @Inject
    private IStateDAO _stateDAO;
    @Inject
    private IWorkflowDAO _workflowDAO;
    @Inject
    private IIconDAO _iconDAO;
    @Inject
    private IActionService _actionService;
    @Inject
    private IPrerequisiteManagementService _prerequisiteManagementService;

    private Icon _icon;
    private Workflow _workflow;
    private Workflow _otherWorkflow;
    private State _state;
    private State _otherState;
    private Action _action;
    private Action _otherAction;
    private Prerequisite _otherPrerequisite;

    @BeforeEach
    protected void createWorkflows( )
    {
        _icon = new Icon( );
        _icon.setName( "icon" );
        _iconDAO.insert( _icon );
        _workflow = createWorkflow( "wf_prerequisite", "all" );
        _otherWorkflow = createWorkflow( "wf_prerequisite_other", "junit_workgroup_without_user" );
        _state = createState( _workflow );
        _otherState = createState( _otherWorkflow );
        _action = createAction( _workflow, _state );
        _otherAction = createAction( _otherWorkflow, _otherState );
        _otherPrerequisite = new Prerequisite( );
        _otherPrerequisite.setIdAction( _otherAction.getId( ) );
        _otherPrerequisite.setPrerequisiteType( PrerequisiteDurationConfig.PREREQUISITE_TYPE );
        _prerequisiteManagementService.createPrerequisite( _otherPrerequisite );
    }

    @AfterEach
    protected void removeWorkflows( )
    {
        _prerequisiteManagementService.deletePrerequisite( _otherPrerequisite.getIdPrerequisite( ) );
        _actionService.remove( _action.getId( ) );
        _actionService.remove( _otherAction.getId( ) );
        _stateDAO.delete( _state.getId( ) );
        _stateDAO.delete( _otherState.getId( ) );
        _workflowDAO.delete( _workflow.getId( ) );
        _workflowDAO.delete( _otherWorkflow.getId( ) );
        _iconDAO.delete( _icon.getId( ) );
    }

    private Workflow createWorkflow( String strName, String strWorkgroup )
    {
        Workflow workflow = new Workflow( );
        workflow.setName( strName );
        workflow.setCreationDate( WorkflowUtils.getCurrentTimestamp( ) );
        workflow.setDescription( strName );
        workflow.setEnabled( true );
        workflow.setWorkgroup( strWorkgroup );
        _workflowDAO.insert( workflow );
        return workflow;
    }

    private State createState( Workflow workflow )
    {
        State state = new State( );
        state.setName( workflow.getName( ) );
        state.setDescription( "description" );
        state.setIcon( _icon );
        state.setInitialState( true );
        state.setRequiredWorkgroupAssigned( false );
        state.setWorkflow( workflow );
        state.setOrder( 1 );
        _stateDAO.insert( state );
        return state;
    }

    private Action createAction( Workflow workflow, State state )
    {
        Action action = new Action( );
        action.setName( workflow.getName( ) );
        action.setDescription( "description" );
        action.setIcon( _icon );
        action.setListIdStateBefore( List.of( state.getId( ) ) );
        action.setStateAfter( state );
        action.setWorkflow( workflow );
        action.setOrder( 0 );
        _actionService.create( action );
        return action;
    }

    private static MockHttpServletRequest request( int nIdAction, Integer nIdPrerequisite )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.setMethod( "POST" );
        request.setParameter( "id_action", Integer.toString( nIdAction ) );
        if ( nIdPrerequisite != null )
        {
            request.setParameter( "id_prerequisite", Integer.toString( nIdPrerequisite ) );
        }
        AdminUserUtils.registerAdminUserWithRight( request, new AdminUser( ), WorkflowJspBean.RIGHT_MANAGE_WORKFLOW );
        return request;
    }

    @Test
    public void testActionOfAnotherWorkgroupRefused( )
    {
        assertThrows( AccessDeniedException.class, ( ) -> _bean.init( request( _otherAction.getId( ), null ), WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }

    @Test
    public void testPrerequisiteOfAnotherActionRefused( )
    {
        assertThrows( AccessDeniedException.class,
                ( ) -> _bean.init( request( _action.getId( ), _otherPrerequisite.getIdPrerequisite( ) ), WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }

    @Test
    public void testActionOfTheWorkgroupAccepted( )
    {
        assertDoesNotThrow( ( ) -> _bean.init( request( _action.getId( ), null ), WorkflowJspBean.RIGHT_MANAGE_WORKFLOW ) );
    }
}
